import NavBar from "@/components/nav-bar";
import { DemoPersona, useAuth } from "@/lib/auth";
import { AlertCircle, CheckCircle2, QrCode, Shield, Ticket, User } from "lucide-react";
import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router";

const DEMO_ACCOUNTS: Array<{
  persona: DemoPersona;
  title: string;
  description: string;
  roles: string[];
  icon: typeof Shield;
}> = [
  {
    persona: "all",
    title: "All-Access Demo User",
    description:
      "Full access to Organizer Dashboard, Ticket Checkout, My Tickets, and Gate QR Scanner.",
    roles: ["ORGANIZER", "ATTENDEE", "STAFF"],
    icon: Shield,
  },
  {
    persona: "organizer",
    title: "Event Organizer",
    description:
      "Create, publish, and edit events and ticket tiers, plus purchase tickets.",
    roles: ["ORGANIZER", "ATTENDEE"],
    icon: CheckCircle2,
  },
  {
    persona: "attendee",
    title: "Ticket Buyer (Attendee)",
    description: "Browse published events, check out passes, and view scannable QR tickets.",
    roles: ["ATTENDEE"],
    icon: Ticket,
  },
  {
    persona: "staff",
    title: "Gate Staff",
    description: "Access the QR Code Scanner to admit and validate attendee passes.",
    roles: ["STAFF"],
    icon: QrCode,
  },
];

const LoginPage: React.FC = () => {
  const {
    isLoading,
    isAuthenticated,
    authMode,
    isDemoMode,
    signinRedirect,
    loginWithDemoPersona,
  } = useAuth();
  const navigate = useNavigate();
  const [submittingPersona, setSubmittingPersona] = useState<DemoPersona | null>(null);
  const [error, setError] = useState<string | undefined>();

  useEffect(() => {
    if (isLoading) {
      return;
    }

    if (isAuthenticated) {
      const redirectPath = localStorage.getItem("redirectPath");
      if (redirectPath) {
        localStorage.removeItem("redirectPath");
      }
      navigate(redirectPath && redirectPath !== "/login" ? redirectPath : "/", {
        replace: true,
      });
      return;
    }

    if (authMode === "oidc" && !isDemoMode) {
      signinRedirect();
    }
  }, [isLoading, isAuthenticated, authMode, isDemoMode, signinRedirect, navigate]);

  const handleDemoLogin = async (persona: DemoPersona) => {
    try {
      setSubmittingPersona(persona);
      setError(undefined);
      await loginWithDemoPersona(persona);
    } catch (err) {
      setError(err instanceof Error ? err.message : "Unable to complete demo sign-in");
      setSubmittingPersona(null);
    }
  };

  if (isLoading || (authMode === "oidc" && !isDemoMode)) {
    return (
      <div className="min-h-screen bg-white text-slate-900 flex items-center justify-center p-4">
        <div className="bg-slate-50 border border-slate-200 rounded-[4px] px-6 py-4 text-sm">
          Redirecting to Ticks Tickets sign-in...
        </div>
      </div>
    );
  }

  if (authMode === "unconfigured") {
    return (
      <div className="min-h-screen bg-white text-slate-900">
        <NavBar />
        <div className="max-w-lg mx-auto px-4 py-12">
          <div className="bg-red-50 border border-red-200 border-l-4 border-l-[#b91c1c] rounded-[4px] p-6 space-y-3">
            <div className="flex items-center gap-2 text-[#b91c1c]">
              <AlertCircle className="h-5 w-5" />
              <h1 className="text-base font-bold">Authentication Not Configured</h1>
            </div>
            <p className="text-xs text-slate-700 leading-relaxed">
              Configure an external OIDC provider (<code>VITE_OIDC_AUTHORITY</code>{" "}
              and <code>SPRING_SECURITY_OAUTH2_RESOURCESERVER_JWT_ISSUER_URI</code>)
              or set <code>DEMO_JWT_SECRET</code> on the backend to enable demo sign-in.
            </p>
            <Link
              to="/"
              className="inline-block text-xs font-semibold text-[#1d4ed8] hover:underline"
            >
              &laquo; Return to Ticks Tickets
            </Link>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-white text-slate-900">
      <NavBar />
      <main className="max-w-xl mx-auto px-4 py-10">
        <div className="bg-white border border-slate-300 rounded-[4px] p-6 space-y-5">
          <div className="border-b border-slate-200 pb-4">
            <p className="text-xs font-bold uppercase tracking-wider text-[#1d4ed8] mb-1">
              Ticks Tickets Access
            </p>
            <h1 className="text-2xl font-bold text-slate-900">
              Sign in to Ticks Tickets
            </h1>
            <p className="text-xs text-slate-600 mt-1">
              Choose a role below to test the live platform with a signed JWT session.
            </p>
          </div>

          {error && (
            <div className="bg-red-50 border border-red-200 border-l-4 border-l-[#b91c1c] rounded-[4px] p-3 flex items-start gap-2">
              <AlertCircle className="h-4 w-4 text-[#b91c1c] shrink-0 mt-0.5" />
              <p className="text-xs text-[#b91c1c]">{error}</p>
            </div>
          )}

          <div className="space-y-3">
            {DEMO_ACCOUNTS.map((account) => {
              const Icon = account.icon;
              const isBusy = submittingPersona === account.persona;
              return (
                <button
                  key={account.persona}
                  type="button"
                  disabled={submittingPersona !== null}
                  onClick={() => handleDemoLogin(account.persona)}
                  className="w-full text-left bg-slate-50 hover:bg-blue-50/50 border border-slate-200 hover:border-[#1d4ed8] rounded-[4px] p-4 transition-colors cursor-pointer disabled:opacity-60 flex items-start gap-3"
                >
                  <div className="h-9 w-9 rounded-[4px] bg-[#1d4ed8] text-white flex items-center justify-center shrink-0 mt-0.5">
                    <Icon className="h-4 w-4" />
                  </div>
                  <div className="flex-1 min-w-0">
                    <div className="flex items-center justify-between gap-2 flex-wrap">
                      <span className="text-sm font-bold text-slate-900">
                        {isBusy ? "Signing in..." : account.title}
                      </span>
                      <div className="flex flex-wrap gap-1">
                        {account.roles.map((role) => (
                          <span
                            key={role}
                            className="text-[10px] font-semibold bg-white border border-slate-200 text-slate-600 px-1.5 py-0.5 rounded-[2px]"
                          >
                            {role}
                          </span>
                        ))}
                      </div>
                    </div>
                    <p className="text-xs text-slate-600 mt-1">
                      {account.description}
                    </p>
                  </div>
                </button>
              );
            })}
          </div>

          <div className="pt-2 border-t border-slate-200 flex items-center justify-between text-xs text-slate-500">
            <span className="inline-flex items-center gap-1">
              <User className="h-3.5 w-3.5" />
              Role-based access enforced by Spring Security
            </span>
            <Link to="/" className="text-[#1d4ed8] hover:underline font-medium">
              Back to Events
            </Link>
          </div>
        </div>
      </main>
    </div>
  );
};

export default LoginPage;
