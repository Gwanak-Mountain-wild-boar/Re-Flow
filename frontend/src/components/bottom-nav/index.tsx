import { useNavigate, useLocation } from 'react-router-dom';
import { House, BarChart2, Receipt, Wallet, Settings } from 'lucide-react';

// ---------------------------------------------------------------------------
// Types
// ---------------------------------------------------------------------------
export type BottomNavRole = 'DONOR' | 'BENEFICIARY' | 'STORE';

interface NavItem {
  label: string;
  path: string;
  icon: React.ComponentType<{ size?: number; style?: React.CSSProperties }>;
}

// ---------------------------------------------------------------------------
// Tab config per role
// ---------------------------------------------------------------------------
const NAV_CONFIG: Record<BottomNavRole, NavItem[]> = {
  DONOR: [
    { label: '홈', path: '/donor', icon: House },
    { label: '기부 통계', path: '/donor?view=stats', icon: BarChart2 },
    { label: '설정', path: '/settings', icon: Settings },
  ],
  BENEFICIARY: [
    { label: '홈', path: '/beneficiary', icon: House },
    { label: '결제 내역', path: '/beneficiary/history', icon: Receipt },
    { label: '설정', path: '/settings', icon: Settings },
  ],
  STORE: [
    { label: '대시보드', path: '/store', icon: House },
    { label: '정산 내역', path: '/store/exchange-history', icon: Wallet },
    { label: '설정', path: '/settings', icon: Settings },
  ],
};

// ---------------------------------------------------------------------------
// BottomNav
// ---------------------------------------------------------------------------
interface BottomNavProps {
  role: BottomNavRole;
}

export default function BottomNav({ role }: BottomNavProps) {
  const navigate = useNavigate();
  const location = useLocation();

  const items = NAV_CONFIG[role];
  const currentPath = location.pathname + location.search;

  return (
    <nav
      className="fixed bottom-0 left-1/2 z-40 w-full max-w-[430px] -translate-x-1/2 backdrop-blur"
      style={{ borderTop: '1px solid var(--border)', background: 'rgba(10, 14, 24, 0.95)' }}
    >
      <ul className="grid grid-cols-3 px-2 pb-5 pt-2">
        {items.map((item) => {
          const Icon = item.icon;
          const active = currentPath === item.path;

          return (
            <li key={item.path}>
              <button
                type="button"
                onClick={() => navigate(item.path)}
                className="flex w-full flex-col items-center justify-center gap-1 rounded-xl py-2"
              >
                <Icon
                  size={18}
                  style={{ color: active ? 'var(--primary-strong)' : 'var(--muted-foreground)' }}
                />
                <span
                  style={{
                    fontSize: 'var(--font-micro)',
                    fontWeight: 'var(--weight-medium)',
                    color: active ? '#ffffff' : 'var(--muted-foreground)',
                  }}
                >
                  {item.label}
                </span>
              </button>
            </li>
          );
        })}
      </ul>
    </nav>
  );
}
