import Link from "next/link";

type SidebarProps = {
  isOpen: boolean;
  onClose: () => void;
};

const navItems = [
  { href: "/", label: "대시보드", icon: "📈" },
  { href: "/indicators/SPREAD_10Y_2Y", label: "금리/통화", icon: "🏦" },
  { href: "/indicators/DXY", label: "환율/원자재", icon: "💱" },
  { href: "/indicators/CPI", label: "거시경제", icon: "📊" },
];

export default function Sidebar({ isOpen, onClose }: SidebarProps) {
  return (
    <>
      {isOpen && (
        <div
          className="fixed inset-0 z-40 bg-black/50 md:hidden"
          onClick={onClose}
          aria-hidden="true"
        />
      )}
      <aside
        className={`fixed inset-y-0 left-0 z-50 flex w-64 transform flex-col bg-gray-900 text-white transition-transform duration-200 md:sticky md:top-0 md:h-screen md:translate-x-0 ${
          isOpen ? "translate-x-0" : "-translate-x-full"
        }`}
      >
        <div className="flex h-16 items-center border-b border-gray-800 px-6">
          <Link href="/" className="flex items-center gap-2 text-lg font-bold">
            <span aria-hidden="true">📈</span>
            <span>Macro Dashboard</span>
          </Link>
        </div>

        <nav className="flex-1 space-y-1 px-3 py-4">
          {navItems.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              className="flex items-center gap-3 rounded-md px-3 py-2 text-sm font-medium text-gray-300 transition-colors hover:bg-gray-800 hover:text-white"
            >
              <span aria-hidden="true">{item.icon}</span>
              <span>{item.label}</span>
            </Link>
          ))}
        </nav>

        <div className="border-t border-gray-800 p-4">
          <div className="flex items-center gap-3">
            <div className="flex h-9 w-9 items-center justify-center rounded-full bg-gray-700 text-sm font-semibold text-gray-200">
              U
            </div>
            <div className="min-w-0">
              <p className="truncate text-sm font-medium text-gray-200">
                사용자 이름
              </p>
              <p className="truncate text-xs text-gray-400">user@example.com</p>
            </div>
          </div>
        </div>
      </aside>
    </>
  );
}
