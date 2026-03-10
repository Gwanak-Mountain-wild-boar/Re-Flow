import type { ReactNode } from 'react';
import { cn } from '@/utils/cn';

interface ModalProps {
  open: boolean;
  title?: string;
  children: ReactNode;
  onClose: () => void;
  className?: string;
}

export default function Modal({ open, title, children, onClose, className }: ModalProps) {
  if (!open) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-black/60 px-4 pb-6 pt-10">
      <button
        type="button"
        aria-label="모달 닫기"
        className="absolute inset-0"
        onClick={onClose}
      />

      <div
        className={cn(
          'relative z-10 w-full max-w-[430px] rounded-3xl border border-[#262d42] bg-[#0f1423] p-5 shadow-2xl',
          className
        )}
      >
        {title && <h2 className="mb-4 text-lg font-semibold text-white">{title}</h2>}
        {children}
      </div>
    </div>
  );
}