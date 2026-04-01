import { useNavigate } from 'react-router-dom';
import { LogOut } from 'lucide-react';
import PageShell from '@/components/page-shell';
import Header from '@/components/header';
import { logout } from '@/api/auth';
import { useAuthStore } from '@/stores/auth-store';
import BottomNav from '@/components/bottom-nav';

export default function SettingsPage() {
  const navigate = useNavigate();
  const clearAuth = useAuthStore((state) => state.clearAuth);
  const role = useAuthStore((state) => state.role);

  const handleLogout = async () => {
    try {
      await logout();
    } catch {
      // ignore
    } finally {
      clearAuth();
      navigate('/login', { replace: true });
    }
  };

  return (
    <PageShell>
      <Header title="설정" />
      <div className="page-content flex flex-col gap-3">
        <button
          type="button"
          className="flex items-center gap-3 rounded-2xl px-4 py-4"
          style={{ background: 'var(--card)', color: 'var(--danger)' }}
          onClick={handleLogout}
        >
          <LogOut size={18} />
          <span
            style={{
              fontSize: 'var(--font-body)',
              fontWeight: 'var(--weight-medium)',
            }}
          >
            로그아웃
          </span>
        </button>
      </div>
      {role === 'DONOR' || role === 'BENEFICIARY' || role === 'STORE' ? (
        <BottomNav role={role as any} />
      ) : null}
    </PageShell>
  );
}
