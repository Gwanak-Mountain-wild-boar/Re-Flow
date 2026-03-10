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
          <p className="text-xs text-[#8f97b4]">{label}</p>
          <p className="mt-2 text-2xl font-bold tracking-tight text-white">{value}</p>
        </div>

        {changeText && (
          <span className="text-xs font-semibold text-[#8de2a5]">
            {changeText}
          </span>
        )}

        {icon}
      </div>
    </Card>
  );
}