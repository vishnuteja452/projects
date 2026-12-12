import { useEffect } from "react";
import { useAuth } from "react-oidc-context";

const LoginPage: React.FC = () => {
  const { isLoading, isAuthenticated, signinRedirect } = useAuth();

  useEffect(() => {
    if (isLoading) {
      return;
    }
    if (!isAuthenticated) {
      signinRedirect();
    }
  }, [isLoading, isAuthenticated, signinRedirect]);

  return (
    <div className="min-h-screen bg-white text-slate-900 flex items-center justify-center p-4">
      <div className="bg-slate-50 border border-slate-200 rounded-[4px] px-6 py-4 text-sm">
        Redirecting to Ticks Tickets sign-in...
      </div>
    </div>
  );
};

export default LoginPage;
