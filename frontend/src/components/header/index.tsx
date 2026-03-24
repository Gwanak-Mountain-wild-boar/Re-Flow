import { ChevronLeft } from 'lucide-react';
import { cn } from '@/utils/cn';

interface HeaderProps {
  title: string;
  onBack?: () => void;
  rightSlot?: React.ReactNode;
  className?: string;
}

export default function Header({ title, onBack, rightSlot, className }: HeaderProps) {
  return (
    <header
      className={cn(
        'sticky top-0 z-30 flex h-14 items-center justify-between px-4 backdrop-blur',
        className
      )}
      style={{ borderBottom: '1px solid var(--border)', background: 'rgba(247, 245, 242, 0.92)' }}
    >
      <div className="flex w-10 items-center justify-start">
        {onBack && (
          <button
            type="button"
            onClick={onBack}
            className="flex h-9 w-9 items-center justify-center rounded-full transition hover:bg-[rgba(214,147,187,0.08)]"
            style={{ color: 'var(--foreground)' }}
          >
            <ChevronLeft size={20} />
          </button>
        )}
      </div>

      <h1 style={{ fontSize: 'var(--font-h2)', fontWeight: 'var(--weight-bold)', color: 'var(--foreground)' }}>{title}</h1>

      <div className="flex w-10 items-center justify-end">{rightSlot}</div>
    </header>
  );
}
