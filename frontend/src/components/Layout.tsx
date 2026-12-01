'use client';

/**
 * Main navigation layout — replaces extrato-cli.sh shell REPL menu.
 *
 * Legacy menu options (extrato-cli.sh):
 *   1 - Register Operation        → /operations/new
 *   2 - List Operations           → /operations
 *   3 - Generate Statement        → /statements/generate
 *   4 - View Raw File             → /statements/download
 *   5 - View Log                  → /statements/log
 *   0 - Exit                      → n/a (close browser tab)
 */
import Link from 'next/link';
import { usePathname } from 'next/navigation';

const navItems = [
  { href: '/operations/new',          label: '1. Register Operation',      icon: '➕' },
  { href: '/operations',              label: '2. List Operations',         icon: '📋' },
  { href: '/statements/generate',     label: '3. Generate Statement',      icon: '📄' },
  { href: '/statements/download',     label: '4. Raw File',                icon: '⬇️'  },
  { href: '/statements/log',          label: '5. View Log',                icon: '📜' },
];

export default function Layout({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();

  return (
    <div className="min-h-screen bg-gray-50 flex">
      {/* Sidebar — mirrors extrato-cli.sh numbered menu */}
      <aside className="w-64 bg-blue-900 text-white flex flex-col">
        <div className="p-6 border-b border-blue-700">
          <h1 className="text-xl font-bold">BANCO AIR S.A.</h1>
          <p className="text-blue-300 text-sm mt-1">Credit System</p>
          <p className="text-blue-400 text-xs mt-1">legacy: banking-va-cobol</p>
        </div>
        <nav className="flex-1 p-4 space-y-2">
          {navItems.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              className={`flex items-center gap-3 px-4 py-3 rounded-lg text-sm font-medium transition-colors ${
                pathname === item.href
                  ? 'bg-blue-700 text-white'
                  : 'text-blue-200 hover:bg-blue-800 hover:text-white'
              }`}
            >
              <span>{item.icon}</span>
              <span>{item.label}</span>
            </Link>
          ))}
        </nav>
        <div className="p-4 border-t border-blue-700 text-blue-400 text-xs">
          <p>Modernized from COBOL</p>
          <p>Stack: Java 21 + Next.js</p>
        </div>
      </aside>

      {/* Main content */}
      <main className="flex-1 p-8 overflow-auto">
        {children}
      </main>
    </div>
  );
}
