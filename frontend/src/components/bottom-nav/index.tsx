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

interface BottomNavStyle {
  background: string;
  borderTop: string;
  activeIcon: string;
  activeLabel: string;
  inactiveColor: string;
}

// ---------------------------------------------------------------------------
// Tab config per role
// ---------------------------------------------------------------------------
const NAV_CONFIG: Record<BottomNavRole, NavItem[]> = {
  DONOR: [
    { label: '홈', path: '/donor', icon: House },
    { label: '기부 내역', path: '/donor/history', icon: BarChart2 },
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

const NAV_STYLE_CONFIG: Record<BottomNavRole, BottomNavStyle> = {
  DONOR: {
    background:
      'linear-gradient(180deg, rgba(255, 248, 250, 0.94) 0%, rgba(249, 241, 233, 0.98) 100%)',
    borderTop: '1px solid rgba(224, 206, 209, 0.92)',
    activeIcon: 'var(--primary)',
    activeLabel: 'var(--foreground)',
    inactiveColor: '#8f8aa0',
  },
  BENEFICIARY: {
    background:
      'linear-gradient(180deg, rgba(255, 248, 250, 0.94) 0%, rgba(249, 241, 233, 0.98) 100%)',
    borderTop: '1px solid rgba(224, 206, 209, 0.92)',
    activeIcon: 'var(--primary)',
    activeLabel: 'var(--foreground)',
    inactiveColor: '#8f8aa0',
  },
  STORE: {
    background:
      'linear-gradient(180deg, rgba(255, 248, 250, 0.94) 0%, rgba(249, 241, 233, 0.98) 100%)',
    borderTop: '1px solid rgba(224, 206, 209, 0.92)',
    activeIcon: 'var(--primary)',
    activeLabel: 'var(--foreground)',
    inactiveColor: '#8f8aa0',
  },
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
  const navStyle = NAV_STYLE_CONFIG[role];
  const currentPath = location.pathname + location.search;

  return (
    <nav
      className="fixed bottom-0 left-1/2 z-40 w-full max-w-[430px] -translate-x-1/2 overflow-hidden rounded-t-[26px] backdrop-blur"
      style={{ borderTop: navStyle.borderTop, background: navStyle.background }}
    >
      <ul className="grid grid-cols-3 px-2 pb-2 pt-3">
        {items.map((item) => {
          const Icon = item.icon;
          const active = currentPath === item.path;

          return (
            <li key={item.path}>
              <button
                type="button"
                onClick={() => navigate(item.path)}
                className="flex w-full flex-col items-center justify-center gap-1 rounded-xl py-2.5"
              >
                <Icon
                  size={18}
                  style={{ color: active ? navStyle.activeIcon : navStyle.inactiveColor }}
                />
                <span
                  style={{
                    fontSize: 'var(--font-micro)',
                    fontWeight: 'var(--weight-medium)',
                    color: active ? navStyle.activeLabel : navStyle.inactiveColor,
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
