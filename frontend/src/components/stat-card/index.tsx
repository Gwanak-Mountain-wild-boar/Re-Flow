import type { ReactNode } from 'react';
import { cn } from '@/utils/cn';
import Card from '@/components/card';

interface StatCardProps {
  label: string;
  value: string;
  changeText?: string;
  icon?: ReactNode;
  className?: string;
}

export default function StatCard({
  label,
  value,
  changeText,
  icon,
  className,
}: StatCardProps) {
  return (
    <Card className={cn('bg-card-gradient', className)}>
      <div className="flex items-start justify-between gap-3">
        <div>
          <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>{label}</p>
          <p
            style={{
              marginTop: 8,
              fontSize: 'var(--font-h3)',
              fontWeight: 'var(--weight-bold)',
              color: '#ffffff',
              letterSpacing: '-0.02em',
            }}
          >
            {value}
          </p>
        </div>

        {changeText && (
          <span style={{ fontSize: 'var(--font-caption)', fontWeight: 'var(--weight-semibold)', color: 'var(--success)' }}>
            {changeText}
          </span>
        )}

        {icon}
      </div>
    </Card>
  );
}