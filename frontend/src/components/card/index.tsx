import type { ReactNode } from 'react';
import { cn } from '@/utils/cn';

interface CardProps {
  children: ReactNode;
  className?: string;
  interactive?: boolean;
}

export default function Card({ children, className, interactive = false }: CardProps) {
  return (
    <div className={cn('card-base p-4', interactive && 'card-interactive', className)}>
      {children}
    </div>
  );
}