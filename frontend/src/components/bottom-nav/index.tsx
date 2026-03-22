import { House, Heart, Receipt, ScanLine, Wallet } from 'lucide-react';

export type BottomNavKey =
  | 'home'
  | 'donation'
  | 'history'
  | 'payment'
  | 'settlement';

interface BottomNavProps {
  current: BottomNavKey;
  onChange?: (key: BottomNavKey) => void;
}

const items = [
  { key: 'home', label: '홈', icon: House },
  { key: 'donation', label: '기부', icon: Heart },
  { key: 'history', label: '내역', icon: Receipt },
  { key: 'payment', label: '결제', icon: ScanLine },
  { key: 'settlement', label: '정산', icon: Wallet },
] as const;

export default function BottomNav({ current, onChange }: BottomNavProps) {
  return (
    <nav
      className="fixed bottom-0 left-1/2 z-40 w-full max-w-[430px] -translate-x-1/2 backdrop-blur"
      style={{ borderTop: '1px solid var(--border)', background: 'rgba(10, 14, 24, 0.95)' }}
    >
      <ul className="grid grid-cols-5 px-2 pb-5 pt-2">
        {items.map((item) => {
          const Icon = item.icon;
          const active = current === item.key;

          return (
            <li key={item.key}>
              <button
                type="button"
                onClick={() => onChange?.(item.key)}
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