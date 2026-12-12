import NavBar from "@/components/nav-bar";
import { TicketDetails, TicketStatus } from "@/domain/domain";
import { getTicket, getTicketQr } from "@/lib/api";
import { formatSafeDate } from "@/lib/utils";
import { Calendar, DollarSign, MapPin, Tag } from "lucide-react";
import { useEffect, useState } from "react";
import { useAuth } from "react-oidc-context";
import { Link, useParams } from "react-router";

const DashboardViewTicketPage: React.FC = () => {
  const [ticket, setTicket] = useState<TicketDetails | undefined>();
  const [qrCodeUrl, setQrCodeUrl] = useState<string | undefined>();
  const [isQrLoading, setIsQrCodeLoading] = useState(true);
  const [error, setError] = useState<string | undefined>();

  const { id } = useParams();
  const { isLoading, user } = useAuth();

  useEffect(() => {
    if (isLoading || !user?.access_token || !id) {
      return;
    }

    const doUseEffect = async (accessToken: string, ticketId: string) => {
      try {
        setIsQrCodeLoading(true);
        setError(undefined);

        setTicket(await getTicket(accessToken, ticketId));
        setQrCodeUrl(
          URL.createObjectURL(await getTicketQr(accessToken, ticketId)),
        );
      } catch (err) {
        if (err instanceof Error) {
          setError(err.message);
        } else if (typeof err === "string") {
          setError(err);
        } else {
          setError("An unknown error has occurred");
        }
      } finally {
        setIsQrCodeLoading(false);
      }
    };

    doUseEffect(user?.access_token, id);

    return () => {
      if (qrCodeUrl) {
        URL.revokeObjectURL(qrCodeUrl);
      }
    };
  }, [user?.access_token, isLoading, id]);

  const getStatusColor = (status: TicketStatus) => {
    switch (status) {
      case TicketStatus.PURCHASED:
        return "text-[#15803d] bg-green-50 border-green-200";
      case TicketStatus.CANCELLED:
        return "text-[#b91c1c] bg-red-50 border-red-200";
      default:
        return "text-slate-600 bg-slate-100 border-slate-300";
    }
  };

  if (!ticket) {
    return (
      <div className="bg-white min-h-screen text-slate-900 flex flex-col">
        <NavBar />
        <div className="flex-1 flex items-center justify-center p-4 text-sm">
          {error ? (
            <div className="max-w-md w-full bg-red-50 border border-red-200 border-l-4 border-l-[#b91c1c] rounded-[4px] p-4 text-[#b91c1c]">
              <strong>Error:</strong> {error}
            </div>
          ) : (
            "Loading ticket..."
          )}
        </div>
      </div>
    );
  }

  return (
    <div className="bg-white min-h-screen text-slate-900 flex flex-col">
      <NavBar />
      <div className="flex-1 flex items-center justify-center p-4">
        <div className="w-full max-w-md bg-white border border-slate-300 rounded-[4px] overflow-hidden">
          <div className="bg-[#1d4ed8] text-white px-5 py-3 flex justify-between items-center">
            <span className="text-xs font-bold uppercase tracking-wider">
              Ticks Tickets Entry Pass
            </span>
            <span
              className={`text-[11px] font-bold px-2 py-0.5 rounded-[2px] border ${getStatusColor(ticket.status)}`}
            >
              {ticket?.status}
            </span>
          </div>

          <div className="p-6 space-y-5">
            <div>
              <h1 className="text-xl font-bold">{ticket.eventName}</h1>
              <div className="flex items-center gap-1.5 text-sm text-slate-600 mt-1">
                <MapPin className="w-4 h-4 shrink-0" />
                <span>{ticket.eventVenue}</span>
              </div>
              <div className="flex items-center gap-1.5 text-xs text-slate-500 mt-1">
                <Calendar className="w-4 h-4 shrink-0" />
                <span>
                  {ticket.eventStart && ticket.eventEnd
                    ? `${formatSafeDate(ticket.eventStart, "Pp")} - ${formatSafeDate(ticket.eventEnd, "Pp")}`
                    : "Dates TBD"}
                </span>
              </div>
            </div>

            <div className="border-y border-dashed border-slate-300 py-6 flex flex-col items-center">
              <div className="border border-slate-300 p-3 rounded-[4px] bg-white">
                <div className="w-36 h-36 flex items-center justify-center">
                  {isQrLoading && (
                    <div className="text-xs text-center text-slate-500">
                      Loading QR...
                    </div>
                  )}
                  {error && (
                    <div className="text-[#b91c1c] text-xs text-center p-2">
                      {error}
                    </div>
                  )}
                  {qrCodeUrl && !isQrLoading && !error && (
                    <img
                      src={qrCodeUrl}
                      alt="QR Code for event"
                      className="w-full h-full object-contain"
                    />
                  )}
                </div>
              </div>
              <p className="text-slate-500 text-xs mt-3">
                Present this QR code at the venue gate
              </p>
            </div>

            <div className="space-y-2 text-sm">
              <div className="flex items-center gap-2">
                <Tag className="w-4 h-4 text-slate-500" />
                <span className="font-medium">{ticket.description}</span>
              </div>
              <div className="flex items-center gap-2">
                <DollarSign className="w-4 h-4 text-slate-500" />
                <span className="font-bold text-slate-900">
                  ${ticket.price}
                </span>
              </div>
            </div>

            <div className="bg-slate-50 border border-slate-200 rounded-[4px] p-2.5 text-center">
              <div className="text-[10px] uppercase text-slate-500 font-bold">
                Ticket ID
              </div>
              <div className="text-xs font-mono text-slate-900 break-all">
                {ticket.id}
              </div>
            </div>

            <div className="text-center">
              <Link
                to="/dashboard/tickets"
                className="text-xs text-[#1d4ed8] hover:underline font-medium"
              >
                &laquo; Back to My Tickets
              </Link>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};

export default DashboardViewTicketPage;
