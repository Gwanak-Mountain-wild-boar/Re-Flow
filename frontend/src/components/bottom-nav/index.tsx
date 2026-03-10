import { House, Heart, Receipt, ScanLine, Wallet } from 'lucide-react';
import { cn } from '@/utils/cn';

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
    <nav className="fixed bottom-0 left-1/2 z-40 w-full max-w-[430px] -translate-x-1/2 border-t border-[#1d2335] bg-[#0d1220]/95 backdrop-blur">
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
                  className={cn(active ? 'text-[#7d84ff]' : 'text-[#77809d]')}
                />
                <span
                  className={cn(
                    'text-[11px] font-medium',
                    active ? 'text-white' : 'text-[#77809d]'
                  )}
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