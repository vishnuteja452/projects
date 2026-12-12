import { useEffect } from "react";
import { useAuth } from "@/lib/auth";
import { Link, useNavigate } from "react-router";

const CallbackPage: React.FC = () => {
  const { isLoading, isAuthenticated, error } = useAuth();
  const navigate = useNavigate();

  const searchParams = new URLSearchParams(window.location.search);
  const hasOAuthParams =
    searchParams.has("code") ||
    searchParams.has("error") ||
    searchParams.has("state");

  useEffect(() => {
    if (isLoading) {
      return;
    }

    if (isAuthenticated) {
      const redirectPath = localStorage.getItem("redirectPath");
      if (redirectPath) {
        localStorage.removeItem("redirectPath");
      }
      navigate(redirectPath || "/", { replace: true });
    }
  }, [isLoading, isAuthenticated, navigate]);

  if (error) {
    return (
      <div className="min-h-screen bg-white text-slate-900 flex items-center justify-center p-4">
        <div className="max-w-md w-full bg-white border border-slate-300 rounded-[4px] p-6 space-y-3">
          <h1 className="text-lg font-bold text-[#b91c1c]">
            Sign-in could not be completed
          </h1>
          <p className="text-sm text-slate-600">{error.message}</p>
          <Link
            to="/"
            className="inline-block text-sm font-medium text-[#1d4ed8] hover:underline"
          >
            &laquo; Return to Ticks Tickets
          </Link>
        </div>
      </div>
    );
  }

  if (!isLoading && !isAuthenticated && !hasOAuthParams) {
    return (
      <div className="min-h-screen bg-white text-slate-900 flex items-center justify-center p-4">
        <div className="max-w-md w-full bg-white border border-slate-300 rounded-[4px] p-6 space-y-3">
          <h1 className="text-lg font-bold text-slate-900">
            No active sign-in session
          </h1>
          <p className="text-sm text-slate-600">
            This callback URL expects an authorization response from an OIDC sign-in redirect.
          </p>
          <div className="flex items-center gap-4 pt-1">
            <Link
              to="/login"
              className="text-sm font-semibold bg-[#1d4ed8] hover:bg-[#1e40af] text-white px-4 py-2 rounded-[4px]"
            >
              Go to Sign In
            </Link>
            <Link
              to="/"
              className="text-sm font-medium text-[#1d4ed8] hover:underline"
            >
              Return to Events
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-white text-slate-900 flex items-center justify-center p-4">
      <div className="bg-slate-50 border border-slate-200 rounded-[4px] px-6 py-4 text-sm">
        {isLoading ? "Processing sign-in..." : "Completing sign-in..."}
      </div>
    </div>
  );
};

export default CallbackPage;
