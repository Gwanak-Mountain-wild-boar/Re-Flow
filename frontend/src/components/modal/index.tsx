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
          'relative z-10 w-full max-w-[430px] p-5 shadow-2xl',
          className
        )}
        style={{
          borderRadius: 'var(--radius-xl)',
          border: '1px solid var(--card-border)',
          background: 'var(--card)',
        }}
      >
        {title && (
          <h2
            style={{
              marginBottom: 16,
              fontSize: 'var(--font-h2)',
              fontWeight: 'var(--weight-semibold)',
              color: '#ffffff',
            }}
          >
            {title}
          </h2>
        )}
        {children}
      </div>
    </div>
  );
}