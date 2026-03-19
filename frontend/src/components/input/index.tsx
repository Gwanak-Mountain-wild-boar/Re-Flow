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
        {label && <label className="mb-2 block text-sm font-medium text-[#d6daea]">{label}</label>}

        <input
          ref={ref}
          className={cn(
            'input-base',
            errorMessage && 'border-[#dc5c72] focus:border-[#dc5c72] focus:ring-[#dc5c72]/20',
            className
          )}
          {...props}
        />

        {errorMessage ? (
          <p className="mt-2 text-xs text-[#dc5c72]">{errorMessage}</p>
        ) : helperText ? (
          <p className="mt-2 text-xs text-[#7f87a4]">{helperText}</p>
        ) : null}
      </div>
    );
  }
);

Input.displayName = 'Input';

export default Input;