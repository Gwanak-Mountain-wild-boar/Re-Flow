import type { ButtonHTMLAttributes, CSSProperties, ReactNode } from 'react';
import { cn } from '@/utils/cn';

type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger';
type ButtonSize = 'sm' | 'md' | 'lg';

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  children: ReactNode;
  variant?: ButtonVariant;
  size?: ButtonSize;
  fullWidth?: boolean;
}

const variantClasses: Record<ButtonVariant, string> = {
  primary:
    'bg-primary-gradient text-white shadow-primary hover:brightness-105 disabled:brightness-75',
  secondary:
    'border hover:brightness-105 disabled:brightness-75',
  ghost: 'bg-transparent hover:brightness-105',
  danger: 'text-white hover:brightness-105 disabled:brightness-75',
};

const variantStyles: Record<ButtonVariant, CSSProperties> = {
  primary: {},
  secondary: {
    background: 'var(--btn-secondary-bg)',
    borderColor: 'var(--btn-secondary-border)',
    color: 'var(--foreground)',
  },
  ghost: {
    background: 'transparent',
    color: 'var(--btn-ghost-text)',
  },
  danger: {
    background: 'var(--btn-danger)',
  },
};

const sizeClasses: Record<ButtonSize, string> = {
  sm: 'h-10 px-4',
  md: 'h-12 px-5',
  lg: 'h-14 px-6',
};

export default function Button({
  children,
  className,
  variant = 'primary',
  size = 'md',
  fullWidth = false,
  type = 'button',
  style,
  ...props
}: ButtonProps) {
  return (
    <button
      type={type}
      className={cn(
        'inline-flex items-center justify-center rounded-[22px] transition active:scale-[0.99] disabled:cursor-not-allowed',
        variantClasses[variant],
        sizeClasses[size],
        fullWidth && 'w-full',
        className
      )}
      style={{
        fontSize: 'var(--font-button)',
        fontWeight: 'var(--weight-semibold)',
        ...variantStyles[variant],
        ...style,
      }}
      {...props}
    >
      {children}
    </button>
  );
}
