import NavBar from "@/components/nav-bar";
import { SimplePagination } from "@/components/simple-pagination";
import { SpringBootPagination, TicketSummary } from "@/domain/domain";
import { listTickets } from "@/lib/api";
import { AlertCircle, Ticket } from "lucide-react";
import { useEffect, useState } from "react";
import { useAuth } from "react-oidc-context";
import { Link } from "react-router";

const DashboardListTickets: React.FC = () => {
  const { isLoading, user } = useAuth();

  const [tickets, setTickets] = useState<
    SpringBootPagination<TicketSummary> | undefined
  >();
  const [error, setError] = useState<string | undefined>();
  const [page, setPage] = useState(0);

  useEffect(() => {
    if (isLoading || !user?.access_token) {
      return;
    }

    const doUseEffect = async () => {
      try {
        setTickets(await listTickets(user.access_token, page));
      } catch (err) {
        if (err instanceof Error) {
          setError(err.message);
        } else if (typeof err === "string") {
          setError(err);
        } else {
          setError("An unknown error occurred");
        }
      }
    };

    doUseEffect();
  }, [isLoading, user?.access_token, page]);

  if (error) {
    return (
      <div className="bg-white min-h-screen text-slate-900">
        <NavBar />
        <div className="max-w-3xl mx-auto p-6">
          <div className="bg-red-50 border border-red-200 border-l-4 border-l-[#b91c1c] rounded-[4px] p-4 flex items-start gap-2.5">
            <AlertCircle className="h-5 w-5 text-[#b91c1c] shrink-0" />
            <div>
              <h2 className="text-sm font-bold text-[#b91c1c]">Error</h2>
              <p className="text-xs mt-0.5">{error}</p>
            </div>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="bg-white min-h-screen text-slate-900">
      <NavBar />

      <div className="max-w-3xl mx-auto px-4">
        <div className="py-6 border-b border-slate-200 mb-5">
          <h1 className="text-2xl font-bold">My Tickets</h1>
          <p className="text-slate-500 text-xs">
            Orders and digital QR passes on Ticks Tickets
          </p>
        </div>

        <div className="space-y-3">
          {tickets?.content.map((ticketItem) => (
            <div
              key={ticketItem.id}
              className="bg-white border border-slate-300 rounded-[4px] overflow-hidden"
            >
              <div className="bg-slate-50 border-b border-slate-200 px-4 py-2 flex flex-wrap justify-between items-center text-xs text-slate-600 gap-2">
                <div className="flex gap-6">
                  <div>
                    <span className="uppercase block text-[10px]">Total</span>
                    <span className="font-bold text-slate-900">
                      ${ticketItem.ticketType.price}
                    </span>
                  </div>
                  <div>
                    <span className="uppercase block text-[10px]">Status</span>
                    <span className="font-bold text-[#15803d]">
                      {ticketItem.status}
                    </span>
                  </div>
                </div>
                <div className="font-mono text-[11px]">
                  PASS # {ticketItem.id}
                </div>
              </div>

              <div className="p-4 flex items-center justify-between gap-4">
                <div className="flex items-center gap-3">
                  <div className="h-10 w-10 bg-blue-50 border border-blue-200 rounded-[4px] flex items-center justify-center">
                    <Ticket className="h-5 w-5 text-[#1d4ed8]" />
                  </div>
                  <div>
                    <h3 className="font-bold text-sm text-slate-900">
                      {ticketItem.ticketType.name}
                    </h3>
                    <p className="text-xs text-slate-500">
                      Digital QR Ticket Pass
                    </p>
                  </div>
                </div>
                <Link
                  to={`/dashboard/tickets/${ticketItem.id}`}
                  className="bg-[#1d4ed8] hover:bg-[#1e40af] text-white text-xs font-semibold px-4 py-2 rounded-[4px] shrink-0"
                >
                  View QR Pass
                </Link>
              </div>
            </div>
          ))}
        </div>

        <div className="flex justify-center py-8">
          {tickets && tickets.totalPages > 0 && (
            <SimplePagination pagination={tickets} onPageChange={setPage} />
          )}
        </div>
      </div>
    </div>
  );
};

export default DashboardListTickets;
