import type { ReactNode } from 'react';
import { cn } from '@/utils/cn';

interface PageShellProps {
  children: ReactNode;
  className?: string;
}

export default function PageShell({ children, className }: PageShellProps) {
  return <div className={cn('app-screen page', className)}>{children}</div>;
}