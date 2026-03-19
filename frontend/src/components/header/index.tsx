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
        'sticky top-0 z-30 flex h-14 items-center justify-between border-b border-[#1d2335] bg-[#101526]/95 px-4 backdrop-blur',
        className
      )}
    >
      <div className="flex w-10 items-center justify-start">
        {onBack && (
          <button
            type="button"
            onClick={onBack}
            className="flex h-9 w-9 items-center justify-center rounded-full text-white transition hover:bg-white/5"
          >
            <ChevronLeft size={20} />
          </button>
        )}
      </div>

      <h1 className="text-base font-semibold text-white">{title}</h1>

      <div className="flex w-10 items-center justify-end">{rightSlot}</div>
    </header>
  );
}