import type { InputHTMLAttributes } from 'react';
import { forwardRef } from 'react';
import { cn } from '@/utils/cn';

interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
  label?: string;
  errorMessage?: string;
  helperText?: string;
}

const Input = forwardRef<HTMLInputElement, InputProps>(
  ({ label, errorMessage, helperText, className, ...props }, ref) => {
    return (
      <div className="w-full">
        {label && (
          <label
            style={{
              display: 'block',
              marginBottom: 8,
              fontSize: 'var(--font-body)',
              fontWeight: 'var(--weight-medium)',
              color: 'var(--muted-foreground)',
            }}
          >
            {label}
          </label>
        )}

        <input
          ref={ref}
          className={cn(
            'input-base',
            errorMessage && 'border-[var(--danger)] focus:border-[var(--danger)]',
            className
          )}
          {...props}
        />

        {errorMessage ? (
          <p style={{ marginTop: 8, fontSize: 'var(--font-caption)', color: 'var(--danger)' }}>{errorMessage}</p>
        ) : helperText ? (
          <p style={{ marginTop: 8, fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>{helperText}</p>
        ) : null}
      </div>
    );
  }
);

Input.displayName = 'Input';

export default Input;
