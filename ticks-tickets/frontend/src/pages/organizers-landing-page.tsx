import NavBar from "@/components/nav-bar";
import { useAuth } from "react-oidc-context";
import { useNavigate } from "react-router";

const OrganizersLandingPage: React.FC = () => {
  const { isLoading } = useAuth();
  const navigate = useNavigate();

  if (isLoading) {
    return (
      <div className="min-h-screen bg-white text-slate-900 flex items-center justify-center text-sm">
        Loading Ticks Tickets...
      </div>
    );
  }

  return (
    <div className="bg-white min-h-screen text-slate-900">
      <NavBar />

      <main className="max-w-[1100px] mx-auto px-4 py-10">
        <div className="bg-slate-50 border border-slate-200 rounded-[4px] p-6 md:p-10 grid grid-cols-1 md:grid-cols-2 gap-8 items-center">
          <div className="space-y-4">
            <p className="text-xs font-bold uppercase tracking-wider text-[#1d4ed8]">
              Ticks Tickets Organizer Portal
            </p>
            <h1 className="text-3xl font-bold leading-tight text-slate-900">
              Create, Manage, and Sell Event Tickets with Ease
            </h1>
            <p className="text-sm text-slate-600 leading-relaxed">
              List your event on Ticks Tickets, configure pricing tiers and
              available inventory, and validate attendee QR codes at the gate.
            </p>
            <div className="flex flex-wrap gap-3 pt-2">
              <button
                type="button"
                className="cursor-pointer bg-[#1d4ed8] hover:bg-[#1e40af] text-white text-sm font-semibold px-5 py-2 rounded-[4px]"
                onClick={() => navigate("/dashboard/events")}
              >
                Create an Event
              </button>
              <button
                type="button"
                className="cursor-pointer bg-white hover:bg-slate-100 border border-slate-300 text-slate-900 text-sm font-semibold px-5 py-2 rounded-[4px]"
                onClick={() => navigate("/")}
              >
                Browse Events
              </button>
            </div>
          </div>

          <div className="bg-white border border-slate-200 rounded-[4px] aspect-square w-full max-w-sm mx-auto overflow-hidden">
            <img
              src="/organizers-landing-hero.png"
              alt="A busy concert"
              className="w-full h-full object-cover"
            />
          </div>
        </div>
      </main>
    </div>
  );
};

export default OrganizersLandingPage;
