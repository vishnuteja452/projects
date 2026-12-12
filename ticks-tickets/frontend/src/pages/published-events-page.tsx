import NavBar from "@/components/nav-bar";
import RandomEventImage from "@/components/random-event-image";
import {
  PublishedEventDetails,
  PublishedEventTicketTypeDetails,
} from "@/domain/domain";
import { getPublishedEvent } from "@/lib/api";
import { AlertCircle, MapPin } from "lucide-react";
import { useEffect, useState } from "react";
import { useAuth } from "react-oidc-context";
import { Link, useParams } from "react-router";

const PublishedEventsPage: React.FC = () => {
  const { isLoading } = useAuth();
  const { id } = useParams();
  const [error, setError] = useState<string | undefined>();
  const [publishedEvent, setPublishedEvent] = useState<
    PublishedEventDetails | undefined
  >();
  const [selectedTicketType, setSelectedTicketType] = useState<
    PublishedEventTicketTypeDetails | undefined
  >();

  useEffect(() => {
    if (!id) {
      setError("ID must be provided!");
      return;
    }

    const doUseEffect = async () => {
      try {
        const eventData = await getPublishedEvent(id);
        setPublishedEvent(eventData);
        if (eventData.ticketTypes.length > 0) {
          setSelectedTicketType(eventData.ticketTypes[0]);
        }
      } catch (err) {
        if (err instanceof Error) {
          setError(err.message);
        } else if (typeof err === "string") {
          setError(err);
        } else {
          setError("An unknown error has occurred");
        }
      }
    };
    doUseEffect();
  }, [id]);

  if (error) {
    return (
      <div className="min-h-screen bg-white text-slate-900">
        <NavBar />
        <div className="max-w-2xl mx-auto p-6">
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

  if (isLoading) {
    return (
      <div className="min-h-screen bg-white text-slate-900 flex items-center justify-center text-sm">
        Loading event...
      </div>
    );
  }

  return (
    <div className="bg-white min-h-screen text-slate-900">
      <NavBar />

      <main className="max-w-[1200px] mx-auto px-4 py-6">
        {/* Breadcrumb */}
        <div className="text-xs text-slate-500 mb-4">
          <Link to="/" className="text-[#1d4ed8] hover:underline">
            All Events
          </Link>{" "}
          &rsaquo; <span>{publishedEvent?.name || "Event Details"}</span>
        </div>

        <div className="bg-white border border-slate-200 rounded-[4px] p-5 md:p-6 grid grid-cols-1 md:grid-cols-12 gap-6">
          {/* Left Image */}
          <div className="md:col-span-4">
            <div className="bg-slate-100 border border-slate-200 rounded-[4px] overflow-hidden">
              <RandomEventImage />
            </div>
          </div>

          {/* Center Event & Tier Selection */}
          <div className="md:col-span-5 space-y-4">
            <div className="border-b border-slate-200 pb-3">
              <h1 className="text-2xl font-bold leading-snug text-slate-900">
                {publishedEvent?.name}
              </h1>
              <p className="text-sm flex items-center gap-1.5 text-slate-600 mt-1">
                <MapPin className="h-4 w-4 shrink-0" />
                <span>Venue: {publishedEvent?.venue}</span>
              </p>
            </div>

            {selectedTicketType && (
              <div>
                <span className="text-xs text-slate-500">Price: </span>
                <span className="text-2xl font-bold text-slate-900">
                  ${selectedTicketType.price}
                </span>
              </div>
            )}

            <div className="space-y-2">
              <h2 className="text-sm font-bold">Select Ticket Tier:</h2>
              <div className="space-y-2">
                {publishedEvent?.ticketTypes?.map((ticketType) => {
                  const isSelected = selectedTicketType?.id === ticketType.id;
                  return (
                    <button
                      type="button"
                      key={ticketType.id}
                      onClick={() => setSelectedTicketType(ticketType)}
                      className={`w-full text-left p-3 rounded-[4px] border cursor-pointer transition-colors ${
                        isSelected
                          ? "border-[#1d4ed8] bg-blue-50/70 ring-1 ring-[#1d4ed8]"
                          : "border-slate-300 bg-white hover:bg-slate-50"
                      }`}
                    >
                      <div className="flex justify-between items-center">
                        <span className="text-sm font-bold text-slate-900">
                          {ticketType.name}
                        </span>
                        <span className="text-sm font-bold text-[#1d4ed8]">
                          ${ticketType.price}
                        </span>
                      </div>
                      {ticketType.description && (
                        <p className="text-xs text-slate-600 mt-1">
                          {ticketType.description}
                        </p>
                      )}
                    </button>
                  );
                })}
              </div>
            </div>
          </div>

          {/* Right Checkout Box */}
          <div className="md:col-span-3">
            <div className="border border-slate-300 rounded-[4px] p-4 space-y-3 bg-slate-50">
              <div className="text-2xl font-bold text-slate-900">
                ${selectedTicketType?.price ?? "—"}
              </div>
              <div className="text-xs font-semibold text-[#15803d]">
                Available — Instant QR Delivery
              </div>
              <p className="text-xs text-slate-600">
                Tier: <strong>{selectedTicketType?.name}</strong>
              </p>
              <p className="text-xs text-slate-600">
                Issued by <strong>Ticks Tickets</strong>.
              </p>
              <Link
                to={`/events/${publishedEvent?.id}/purchase/${selectedTicketType?.id}`}
                className="block pt-1"
              >
                <button
                  type="button"
                  disabled={!selectedTicketType}
                  className="w-full bg-[#1d4ed8] hover:bg-[#1e40af] text-white text-sm font-semibold py-2.5 rounded-[4px] cursor-pointer disabled:opacity-50"
                >
                  Buy Ticket
                </button>
              </Link>
            </div>
          </div>
        </div>
      </main>
    </div>
  );
};

export default PublishedEventsPage;
