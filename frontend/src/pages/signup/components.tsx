import type { ChangeEvent, ReactNode } from "react";
import { useState, useRef, useEffect } from "react";
import {
  ChevronDown,
  Heart,
  MapPinned,
  Store,
  Upload,
  WalletCards,
} from "lucide-react";
import { cn } from "@/utils/cn";

interface SignupPageShellProps {
  children: ReactNode;
  className?: string;
}

interface SignupSectionTitleProps {
  title: string;
  description?: string;
  centered?: boolean;
}

interface SignupTextFieldProps {
  label: string;
  placeholder: string;
  value: string;
  onChange: (value: string) => void;
  type?: "text" | "email" | "password";
  inputMode?: React.InputHTMLAttributes<HTMLInputElement>["inputMode"];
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
  accent: "pink" | "purple" | "orange";
  icon: "heart" | "wallet" | "store";
  onClick: () => void;
}

const accentStyles = {
  pink: {
    color: "#d691b8",
    iconBackground: "rgba(246, 235, 241, 0.98)",
  },
  purple: {
    color: "#ae99de",
    iconBackground: "rgba(239, 235, 249, 0.98)",
  },
  orange: {
    color: "#e6a873",
    iconBackground: "rgba(250, 239, 229, 0.98)",
  },
} as const;

const roleIcons = {
  heart: Heart,
  wallet: WalletCards,
  store: Store,
} as const;

export function SignupPageShell({ children, className }: SignupPageShellProps) {
  return (
    <main
      className={cn(
        "mx-auto flex min-h-[calc(100vh-56px)] max-w-md flex-col px-6 pb-16 pt-10",
        className,
      )}
    >
      {children}
    </main>
  );
}

export function SignupBrandMark() {
  return (
    <div className="mb-12 flex justify-center">
      <div
        className="flex h-[140px] w-[140px] flex-col items-center justify-center rounded-[28px]"
        style={{
          background:
            "radial-gradient(circle at 50% 24%, rgba(227, 244, 255, 0.96) 0%, rgba(245, 232, 239, 0.94) 54%, rgba(243, 220, 205, 0.72) 100%)",
          boxShadow: "0 18px 34px rgba(214, 147, 187, 0.16)",
        }}
      >
        <div
          style={{
            fontSize: "42px",
            lineHeight: 1,
            marginBottom: 10,
          }}
        >
          🐰
        </div>
        <div className="text-center">
          <div
            style={{
              fontSize: "29px",
              fontWeight: "var(--weight-bold)",
              letterSpacing: "-0.04em",
            }}
            className="text-gradient"
          >
            Re:Flow
          </div>
          <p
            style={{
              margin: "4px 0 0",
              fontSize: "9px",
              color: "#64708d",
              fontWeight: "var(--weight-semibold)",
              letterSpacing: "0.08em",
            }}
          >
            BLOCKCHAIN SERVICE
          </p>
        </div>
      </div>
    </div>
  );
}

export function SignupSectionTitle({
  title,
  description,
  centered = false,
}: SignupSectionTitleProps) {
  return (
    <section className={cn("mb-7", centered && "text-center")}>
      <h2
        style={{
          fontSize: "30px",
          lineHeight: 1.25,
          fontWeight: "var(--weight-bold)",
          letterSpacing: "-0.04em",
          color: "var(--foreground)",
          margin: 0,
        }}
      >
        {title}
      </h2>
      {description ? (
        <p
          className="mt-4"
          style={{
            fontSize: "15px",
            lineHeight: 1.65,
            color: "var(--muted-foreground)",
            fontWeight: "var(--weight-medium)",
            marginBottom: 0,
          }}
        >
          {description}
        </p>
      ) : null}
    </section>
  );
}

export function SignupRoleCard({
  title,
  description,
  accent,
  icon,
  onClick,
}: SignupRoleCardProps) {
  const Icon = roleIcons[icon];
  const style = accentStyles[accent];

  return (
    <button
      type="button"
      onClick={onClick}
      className="card-base card-interactive w-full rounded-[32px] px-10 py-8 text-left"
      style={{
        background: "rgba(255, 255, 255, 0.88)",
        borderColor: "rgba(225, 216, 229, 0.9)",
        boxShadow: "0 10px 22px rgba(182, 177, 194, 0.12)",
      }}
    >
      <div className="flex items-center gap-5 px-4 py-4">
        <div
          className="flex h-[68px] w-[68px] shrink-0 items-center justify-center rounded-[18px]"
          style={{ background: style.iconBackground, color: style.color }}
        >
          <Icon size={38} strokeWidth={1.9} />
        </div>
        <div className="min-w-0 flex-1">
          <h3
            style={{
              fontSize: "21px",
              fontWeight: "var(--weight-bold)",
              color: "var(--foreground)",
              letterSpacing: "-0.03em",
              margin: 0,
            }}
          >
            {title}
          </h3>
          <p
            style={{
              fontSize: "15px",
              lineHeight: 1.55,
              color: "var(--muted-foreground)",
              margin: "4px 0 0",
            }}
          >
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
  type = "text",
  inputMode,
  helperText,
}: SignupTextFieldProps) {
  return (
    <div className="space-y-2.5">
      <label
        style={{
          fontSize: "var(--font-body)",
          fontWeight: "var(--weight-semibold)",
          color: "var(--foreground)",
        }}
      >
        {label}
      </label>
      <input
        type={type}
        value={value}
        inputMode={inputMode}
        onChange={(event) => onChange(event.target.value)}
        placeholder={placeholder}
        className="input-base rounded-[22px] px-4 text-[15px]"
      />
      {helperText ? (
        <p
          style={{
            fontSize: "var(--font-caption)",
            color: "var(--muted-foreground)",
          }}
        >
          {helperText}
        </p>
      ) : null}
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
  const [open, setOpen] = useState(false);
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const handleClickOutside = (e: MouseEvent) => {
      if (ref.current && !ref.current.contains(e.target as Node)) {
        setOpen(false);
      }
    };
    document.addEventListener("mousedown", handleClickOutside);
    return () => document.removeEventListener("mousedown", handleClickOutside);
  }, []);

  const selected = options.find((o) => o.value === value);

  return (
    <div className="space-y-2.5">
      <label
        style={{
          fontSize: "var(--font-body)",
          fontWeight: "var(--weight-semibold)",
          color: "var(--foreground)",
        }}
      >
        {label}
      </label>
      <div className="relative" ref={ref}>
        <button
          type="button"
          onClick={() => setOpen((prev) => !prev)}
          className="input-base flex appearance-none items-center rounded-[22px] px-4 pr-12 text-[15px]"
          style={{
            color: selected ? "var(--foreground)" : "var(--input-placeholder)",
            textAlign: "left",
          }}
        >
          {selected ? selected.label : placeholder}
        </button>
        <ChevronDown
          size={20}
          className={cn(
            "pointer-events-none absolute right-4 top-1/2 -translate-y-1/2 transition-transform duration-150",
            open && "rotate-180",
          )}
          style={{ color: "#8b96af" }}
        />
        {open && (
          <div
            className="absolute left-0 right-0 top-[calc(100%+6px)] z-10 overflow-hidden rounded-[18px] border py-1"
            style={{
              background: "var(--card)",
              borderColor: "var(--card-border)",
              boxShadow: "var(--shadow-card-elevated)",
            }}
          >
            {options.map((option) => (
              <button
                key={option.value}
                type="button"
                onClick={() => {
                  onChange(option.value);
                  setOpen(false);
                }}
                className="flex w-full items-center gap-2.5 rounded-[12px] px-4 py-3.5 text-left text-[15px] transition-colors hover:bg-[var(--primary-soft)] hover:text-[var(--primary)] active:bg-[var(--primary-soft)] active:text-[var(--primary)]"
                style={{
                  color:
                    option.value === value
                      ? "var(--primary)"
                      : "var(--foreground)",
                  fontWeight:
                    option.value === value
                      ? "var(--weight-semibold)"
                      : "var(--weight-normal)",
                  background:
                    option.value === value
                      ? "var(--primary-soft)"
                      : "transparent",
                }}
              >
                <span
                  className="h-1.5 w-1.5 shrink-0 rounded-full transition-colors"
                  style={{
                    background:
                      option.value === value ? "var(--primary)" : "transparent",
                  }}
                />
                {option.label}
              </button>
            ))}
          </div>
        )}
      </div>
      {helperText ? (
        <p
          style={{
            fontSize: "var(--font-caption)",
            color: "var(--muted-foreground)",
          }}
        >
          {helperText}
        </p>
      ) : null}
    </div>
  );
}

export function SignupFileField({
  label,
  fileName,
  helperText,
  accept,
  onChange,
}: SignupFileFieldProps) {
  const handleChange = (event: ChangeEvent<HTMLInputElement>) => {
    onChange(event.target.files?.[0]);
  };

  return (
    <div className="space-y-2.5">
      <label
        style={{
          fontSize: "var(--font-body)",
          fontWeight: "var(--weight-semibold)",
          color: "var(--foreground)",
        }}
      >
        {label}
      </label>
      <label
        className="flex min-h-[58px] cursor-pointer items-center gap-3 rounded-[22px] border px-4 py-3 transition hover:brightness-105"
        style={{
          borderColor: "var(--input-border)",
          background: "var(--input)",
        }}
      >
        <Upload size={20} style={{ color: "#8b96af" }} />
        <div className="min-w-0">
          <div
            className="truncate text-[15px] font-medium"
            style={{ color: "var(--foreground)" }}
          >
            {fileName || "파일을 선택해주세요"}
          </div>
          <div
            style={{
              fontSize: "var(--font-caption)",
              color: "var(--muted-foreground)",
            }}
          >
            PDF, JPG, PNG 파일 업로드
          </div>
        </div>
        <input
          type="file"
          accept={accept}
          onChange={handleChange}
          className="hidden"
        />
      </label>
      {helperText ? (
        <p
          style={{
            fontSize: "var(--font-caption)",
            color: "var(--muted-foreground)",
          }}
        >
          {helperText}
        </p>
      ) : null}
    </div>
  );
}

export function SignupCheckbox({
  checked,
  onChange,
  label,
}: SignupCheckboxProps) {
  return (
    <label
      className="flex items-center gap-3"
      style={{
        color: "var(--foreground)",
        fontSize: "var(--font-body)",
        fontWeight: "var(--weight-medium)",
      }}
    >
      <input
        type="checkbox"
        checked={checked}
        onChange={(event) => onChange(event.target.checked)}
        className="h-5 w-5 rounded border"
        style={{ accentColor: "var(--primary)" }}
      />
      <span>{label}</span>
    </label>
  );
}

export function SignupFormCard({ children }: SignupPageShellProps) {
  return (
    <div
      className="rounded-[28px] border px-5 py-5"
      style={{
        background: "rgba(255, 255, 255, 0.88)",
        borderColor: "rgba(225, 216, 229, 0.9)",
      }}
    >
      <div className="space-y-5">{children}</div>
    </div>
  );
}

export function SignupInfoBanner({ children }: SignupPageShellProps) {
  return (
    <div
      className="flex items-start gap-3 rounded-[22px] border px-4 py-3"
      style={{
        borderColor: "rgba(214, 147, 187, 0.22)",
        background: "rgba(214, 147, 187, 0.08)",
      }}
    >
      <MapPinned
        size={18}
        className="mt-0.5 shrink-0"
        style={{ color: "var(--primary)" }}
      />
      <p
        style={{
          fontSize: "13px",
          lineHeight: 1.55,
          color: "var(--muted-foreground)",
        }}
      >
        {children}
      </p>
    </div>
  );
}
