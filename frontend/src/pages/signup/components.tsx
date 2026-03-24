import type { ChangeEvent, ReactNode } from 'react';
import {
  ChevronDown,
  Heart,
  MapPinned,
  Store,
  Upload,
  WalletCards,
} from 'lucide-react';
import { cn } from '@/utils/cn';

interface SignupPageShellProps {
  children: ReactNode;
}

interface SignupSectionTitleProps {
  title: string;
  description?: string;
}

interface SignupTextFieldProps {
  label: string;
  placeholder: string;
  value: string;
  onChange: (value: string) => void;
  type?: 'text' | 'email' | 'password';
  inputMode?: React.InputHTMLAttributes<HTMLInputElement>['inputMode'];
  helperText?: string;
}

interface SignupSelectFieldProps {
  label: string;
  value: string;
  onChange: (value: string) => void;
  placeholder: string;
  options: Array<{ label: string; value: string }>;
  helperText?: string;
}

interface SignupFileFieldProps {
  label: string;
  fileName?: string;
  helperText?: string;
  accept?: string;
  onChange: (file?: File) => void;
}

interface SignupCheckboxProps {
  checked: boolean;
  onChange: (checked: boolean) => void;
  label: string;
}

interface SignupRoleCardProps {
  title: string;
  description: string;
  accent: 'blue' | 'green' | 'orange';
  icon: 'heart' | 'wallet' | 'store';
  onClick: () => void;
}

const accentStyles = {
  blue: {
    color: '#5E86FF',
    borderColor: 'rgba(94, 134, 255, 0.24)',
    boxShadow: '0 12px 28px rgba(29, 58, 132, 0.18)',
  },
  green: {
    color: '#7AD97A',
    borderColor: 'rgba(122, 217, 122, 0.24)',
    boxShadow: '0 12px 28px rgba(32, 102, 51, 0.16)',
  },
  orange: {
    color: '#FF9A47',
    borderColor: 'rgba(255, 154, 71, 0.24)',
    boxShadow: '0 12px 28px rgba(128, 69, 17, 0.16)',
  },
} as const;

const roleIcons = {
  heart: Heart,
  wallet: WalletCards,
  store: Store,
} as const;

export function SignupPageShell({ children }: SignupPageShellProps) {
  return <main className="mx-auto flex min-h-[calc(100vh-56px)] max-w-md flex-col px-6 pb-16 pt-10">{children}</main>;
}

export function SignupBrandMark() {
  return (
    <div className="mb-10 flex justify-center">
      <div className="flex items-center gap-2.5">
        <div className="relative h-10 w-14">
          <div
            className="absolute left-0 top-1 h-8 w-8 rounded-full border-[5px]"
            style={{ borderColor: '#2450A4' }}
          />
          <div
            className="absolute right-0 top-1 h-8 w-8 rounded-full border-[5px]"
            style={{ borderColor: '#2450A4' }}
          />
          <div className="absolute left-[19px] top-3 h-5 w-5 rotate-45 rounded-md border-[5px]" style={{ borderColor: '#17336D' }} />
        </div>
        <div className="flex flex-col">
          <span className="text-gradient text-[28px] font-bold leading-none">Re:Flow</span>
          <span style={{ fontSize: '11px', color: '#d8deef', fontWeight: 600 }}>지역과 함께하는 투명한 순환</span>
        </div>
      </div>
    </div>
  );
}

export function SignupSectionTitle({ title, description }: SignupSectionTitleProps) {
  return (
    <section className="mb-7">
      <h2 style={{ fontSize: '28px', lineHeight: 1.25, fontWeight: 'var(--weight-bold)', letterSpacing: '-0.03em' }}>{title}</h2>
      {description ? (
        <p className="mt-3" style={{ fontSize: '15px', lineHeight: 1.6, color: '#c7d0e5', fontWeight: 'var(--weight-medium)' }}>
          {description}
        </p>
      ) : null}
    </section>
  );
}

export function SignupRoleCard({ title, description, accent, icon, onClick }: SignupRoleCardProps) {
  const Icon = roleIcons[icon];
  const style = accentStyles[accent];

  return (
    <button
      type="button"
      onClick={onClick}
      className="card-base card-interactive w-full rounded-[24px] px-7 py-8 text-left"
      style={{
        background: 'linear-gradient(180deg, rgba(24, 30, 48, 0.98) 0%, rgba(22, 27, 42, 0.98) 100%)',
        borderColor: style.borderColor,
        boxShadow: '0 8px 22px rgba(0, 0, 0, 0.22)',
      }}
    >
      <div className="flex items-center gap-4">
        <div
          className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl ml-2"
          style={{ background: 'rgba(255, 255, 255, 0.08)', color: style.color }}
        >
          <Icon size={20} strokeWidth={2.2} />
        </div>
        <div className="flex flex-1 flex-col gap-1.5 min-w-0">
          <h3 style={{ fontSize: '18px', fontWeight: 'var(--weight-bold)', color: '#ffffff' }}>
            {title}
          </h3>
          <p style={{ fontSize: '13px', lineHeight: 1.5, color: '#dce5f8' }}>
            {description}
          </p>
        </div>
      </div>
    </button>
  );
}

export function SignupTextField({
  label,
  placeholder,
  value,
  onChange,
  type = 'text',
  inputMode,
  helperText,
}: SignupTextFieldProps) {
  return (
    <div className="space-y-2.5">
      <label style={{ fontSize: 'var(--font-body)', fontWeight: 'var(--weight-semibold)', color: '#ffffff' }}>{label}</label>
      <input
        type={type}
        value={value}
        inputMode={inputMode}
        onChange={(event) => onChange(event.target.value)}
        placeholder={placeholder}
        className="input-base h-12 rounded-2xl px-4 text-[15px]"
      />
      {helperText ? <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>{helperText}</p> : null}
    </div>
  );
}

export function SignupSelectField({
  label,
  value,
  onChange,
  placeholder,
  options,
  helperText,
}: SignupSelectFieldProps) {
  return (
    <div className="space-y-2.5">
      <label style={{ fontSize: 'var(--font-body)', fontWeight: 'var(--weight-semibold)', color: '#ffffff' }}>{label}</label>
      <div className="relative">
        <select
          value={value}
          onChange={(event) => onChange(event.target.value)}
          className={cn(
            'input-base h-12 appearance-none rounded-2xl px-4 pr-12 text-[15px]',
            !value && 'text-[var(--input-placeholder)]'
          )}
        >
          <option value="" disabled>
            {placeholder}
          </option>
          {options.map((option) => (
            <option key={option.value} value={option.value}>
              {option.label}
            </option>
          ))}
        </select>
        <ChevronDown
          size={20}
          className="pointer-events-none absolute right-4 top-1/2 -translate-y-1/2"
          style={{ color: '#a7b1c8' }}
        />
      </div>
      {helperText ? <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>{helperText}</p> : null}
    </div>
  );
}

export function SignupFileField({ label, fileName, helperText, accept, onChange }: SignupFileFieldProps) {
  const handleChange = (event: ChangeEvent<HTMLInputElement>) => {
    onChange(event.target.files?.[0]);
  };

  return (
    <div className="space-y-2.5">
      <label style={{ fontSize: 'var(--font-body)', fontWeight: 'var(--weight-semibold)', color: '#ffffff' }}>{label}</label>
      <label
        className="flex min-h-12 cursor-pointer items-center gap-3 rounded-2xl border px-4 py-3 transition hover:brightness-110"
        style={{ borderColor: 'var(--input-border)', background: 'var(--input)' }}
      >
        <Upload size={20} style={{ color: '#aab4cb' }} />
        <div className="min-w-0">
          <div className="truncate text-[15px] font-medium text-white">
            {fileName || '파일을 선택해주세요'}
          </div>
          <div style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
            PDF, JPG, PNG 형식 지원
          </div>
        </div>
        <input type="file" accept={accept} onChange={handleChange} className="hidden" />
      </label>
      {helperText ? <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>{helperText}</p> : null}
    </div>
  );
}

export function SignupCheckbox({ checked, onChange, label }: SignupCheckboxProps) {
  return (
    <label className="flex items-center gap-3" style={{ color: '#edf2ff', fontSize: 'var(--font-body)', fontWeight: 'var(--weight-medium)' }}>
      <input
        type="checkbox"
        checked={checked}
        onChange={(event) => onChange(event.target.checked)}
        className="h-5 w-5 rounded border"
        style={{ accentColor: 'var(--primary)' }}
      />
      <span>{label}</span>
    </label>
  );
}

export function SignupFormCard({ children }: SignupPageShellProps) {
  return (
    <div
      className="rounded-[24px] border px-5 py-5"
      style={{ background: 'rgba(13, 18, 30, 0.92)', borderColor: 'rgba(61, 79, 114, 0.28)' }}
    >
      <div className="space-y-5">{children}</div>
    </div>
  );
}

export function SignupInfoBanner({ children }: SignupPageShellProps) {
  return (
    <div
      className="flex items-start gap-3 rounded-2xl border px-4 py-3"
      style={{ borderColor: 'rgba(59, 130, 246, 0.28)', background: 'rgba(37, 99, 235, 0.1)' }}
    >
      <MapPinned size={18} className="mt-0.5 shrink-0" style={{ color: '#7fb0ff' }} />
      <p style={{ fontSize: '13px', lineHeight: 1.55, color: '#dbe8ff' }}>{children}</p>
    </div>
  );
}