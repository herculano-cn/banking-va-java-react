import './globals.css';
import AppShell from '@/components/AppShell';

export const metadata = {
  title: 'Banco AIR — Credit Operations',
  description: 'Credit Operations System — Banco AIR S.A.',
};

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <body>
        <AppShell>{children}</AppShell>
      </body>
    </html>
  );
}
