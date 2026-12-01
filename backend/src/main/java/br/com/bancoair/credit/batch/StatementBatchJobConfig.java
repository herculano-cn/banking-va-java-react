package br.com.bancoair.credit.batch;

import br.com.bancoair.credit.service.StatementGenerationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.*;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.transaction.PlatformTransactionManager;

import java.time.LocalDate;
import java.util.List;

/**
 * Spring Batch job configuration — modernizes EXTCRDJ JCL batch job.
 *
 * JCL EXTCRDJ structure mapped:
 *   STEP010 (PGM=PGMEXTRT)  → generateStatementStep (Tasklet)
 *   STEP020 (IEFBR14 check) → validateOutputStep    (Tasklet)
 *   STEP030 (IEBGENER print)→ distributeStatementStep (Tasklet — currently: file ready for download)
 *
 * JCL COND code logic:
 *   COND(4,LT) → ExitStatus.FAILED stops subsequent steps
 *   RC 0-3 → catalog (success) → mapped to ExitStatus.COMPLETED
 *   RC 4-11→ warning           → mapped to ExitStatus.COMPLETED with warning in logs
 *   RC ≥12 → abort             → mapped to ExitStatus.FAILED
 *
 * Scheduling:
 *   JCL: TIME window 22:00-01:00 → @Scheduled cron "0 0 22 * * *" (BR-Batch-001)
 */
@Configuration
public class StatementBatchJobConfig {

    private static final Logger log = LoggerFactory.getLogger(StatementBatchJobConfig.class);

    private final StatementGenerationService generationService;
    private final JobLauncher jobLauncher;
    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;

    public StatementBatchJobConfig(StatementGenerationService generationService,
                                   JobLauncher jobLauncher,
                                   JobRepository jobRepository,
                                   PlatformTransactionManager transactionManager) {
        this.generationService = generationService;
        this.jobLauncher       = jobLauncher;
        this.jobRepository     = jobRepository;
        this.transactionManager = transactionManager;
    }

    // ── STEP010: Generate Statement (PGM=PGMEXTRT) ────────────────────────────
    @Bean
    public Step generateStatementStep() {
        Tasklet tasklet = (contribution, chunkContext) -> {
            JobParameters params = chunkContext.getStepContext().getStepExecution()
                    .getJobParameters();
            String account  = params.getString("accountNumber", "0000000000");
            String agency   = params.getString("agencyCode", account.substring(0, 4));
            String dateStr  = params.getString("referenceDate", LocalDate.now().toString());
            LocalDate refDate = LocalDate.parse(dateStr);

            log.info("[STEP010] Executing PGM=PGMEXTRT — account={}, agency={}, date={}",
                    account, agency, refDate);

            StatementGenerationService.StatementResult result =
                    generationService.generateStatement(account, agency, refDate);

            // Map COBOL return code → ExitStatus (mirrors JCL COND logic)
            if (result.isAborted()) {
                contribution.setExitStatus(ExitStatus.FAILED);
                log.error("[STEP010] RC=12 — generation aborted: {}", result.errorMessage());
            } else if (result.hasWarnings()) {
                log.warn("[STEP010] RC=4 — completed with {} errors", result.errorCount());
            } else {
                log.info("[STEP010] RC=0 — success. Operations={}, Lines={}",
                        result.operationCount(), result.lineCount());
            }

            chunkContext.getStepContext().getStepExecution().getJobExecution()
                    .getExecutionContext().put("statementFile",
                            result.statementFilePath() != null ? result.statementFilePath().toString() : "");
            chunkContext.getStepContext().getStepExecution().getJobExecution()
                    .getExecutionContext().putLong("operationCount", result.operationCount());
            chunkContext.getStepContext().getStepExecution().getJobExecution()
                    .getExecutionContext().putInt("returnCode", result.returnCode());

            return RepeatStatus.FINISHED;
        };

        return new StepBuilder("generateStatementStep", jobRepository)
                .tasklet(tasklet, transactionManager)
                .build();
    }

    // ── STEP020: Validate Output (IEFBR14 check equivalent) ──────────────────
    @Bean
    public Step validateOutputStep() {
        Tasklet tasklet = (contribution, chunkContext) -> {
            var jobCtx = chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext();
            int returnCode = jobCtx.containsKey("returnCode") ? (int) jobCtx.get("returnCode") : 0;

            log.info("[STEP020] Validating return code from STEP010: RC={}", returnCode);

            // JCL COND: if RC between 4 and 12, skip STEP030
            if (returnCode >= 4 && returnCode < 12) {
                log.warn("[STEP020] RC={} — skipping print step (STEP030)", returnCode);
                chunkContext.getStepContext().getStepExecution().getJobExecution()
                        .getExecutionContext().put("skipPrint", true);
            }
            return RepeatStatus.FINISHED;
        };

        return new StepBuilder("validateOutputStep", jobRepository)
                .tasklet(tasklet, transactionManager)
                .build();
    }

    // ── STEP030: Distribute Statement (IEBGENER equivalent) ──────────────────
    @Bean
    public Step distributeStatementStep() {
        Tasklet tasklet = (contribution, chunkContext) -> {
            var jobCtx2 = chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext();
            boolean skipPrint = jobCtx2.containsKey("skipPrint") ? (boolean) jobCtx2.get("skipPrint") : false;

            if (skipPrint) {
                log.info("[STEP030] Skipped — RC condition met (equivalent to JCL COND(4,LT))");
                return RepeatStatus.FINISHED;
            }

            var jobCtx3 = chunkContext.getStepContext().getStepExecution().getJobExecution().getExecutionContext();
            String statementFile = jobCtx3.containsKey("statementFile") ? (String) jobCtx3.get("statementFile") : "";

            // IEBGENER equivalent: file is available for download via REST API
            log.info("[STEP030] Statement available at: {}", statementFile);
            log.info("[STEP030] Distribution: file ready for download via GET /api/v1/statements/download");

            return RepeatStatus.FINISHED;
        };

        return new StepBuilder("distributeStatementStep", jobRepository)
                .tasklet(tasklet, transactionManager)
                .build();
    }

    // ── Job: EXTCRDJ ──────────────────────────────────────────────────────────
    @Bean
    public Job statementGenerationJob() {
        return new JobBuilder("statementGenerationJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .start(generateStatementStep())
                .next(validateOutputStep())
                .next(distributeStatementStep())
                .build();
    }

    /**
     * Scheduled nightly execution — mirrors JCL TIME window 22:00-01:00.
     * Cron: "0 0 22 * * *" = every day at 22:00.
     * Processes all active accounts — in production this would be parameterized.
     */
    @Scheduled(cron = "${bancoair.batch.cron:0 0 22 * * *}")
    public void scheduledStatementGeneration() {
        log.info("[EXTCRDJ] Nightly batch job triggered (equivalent to JCL scheduled execution)");
        // In production: iterate over active accounts from the database
        // For demonstration, logs the trigger event
        log.info("[EXTCRDJ] Use POST /api/v1/batch/statements to trigger for specific accounts");
    }
}
