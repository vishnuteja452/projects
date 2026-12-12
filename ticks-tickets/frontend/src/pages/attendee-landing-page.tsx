import { useAuth } from "@/lib/auth";
import { Link } from "react-router";
import { AlertCircle } from "lucide-react";
import { useEffect, useState } from "react";
import { PublishedEventSummary, SpringBootPagination } from "@/domain/domain";
import { listPublishedEvents, searchPublishedEvents } from "@/lib/api";
import PublishedEventCard from "@/components/published-event-card";
import { SimplePagination } from "@/components/simple-pagination";
import NavBar from "@/components/nav-bar";

const AttendeeLandingPage: React.FC = () => {
  const { isLoading } = useAuth();

  const [page, setPage] = useState(0);
  const [publishedEvents, setPublishedEvents] = useState<
    SpringBootPagination<PublishedEventSummary> | undefined
  >();
  const [error, setError] = useState<string | undefined>();
  const [query, setQuery] = useState<string>("");

  useEffect(() => {
    if (query.trim().length > 0) {
      queryPublishedEvents();
    } else {
      refreshPublishedEvents();
    }
  }, [page]);

  const refreshPublishedEvents = async () => {
    try {
      setError(undefined);
      setPublishedEvents(await listPublishedEvents(page));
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

  const queryPublishedEvents = async () => {
    const trimmed = query.trim();
    if (!trimmed) {
      await refreshPublishedEvents();
      return;
    }

    try {
      setError(undefined);
      setPublishedEvents(await searchPublishedEvents(trimmed, page));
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

  if (isLoading) {
    return (
      <div className="min-h-screen bg-white text-slate-900 flex items-center justify-center text-sm">
        Loading Ticks Tickets...
      </div>
    );
  }

  return (
    <div className="bg-white min-h-screen text-slate-900">
      <NavBar
        searchValue={query}
        onSearchChange={setQuery}
        onSearchSubmit={queryPublishedEvents}
      />

      {/* Clean White/Slate Hero Box */}
      <div className="max-w-[1440px] mx-auto px-4 pt-5">
        <div className="bg-slate-50 border border-slate-200 rounded-[4px] overflow-hidden grid grid-cols-1 md:grid-cols-3">
          <div className="md:col-span-2 p-6 md:p-8 flex flex-col justify-center">
            <p className="text-xs uppercase tracking-wider text-[#1d4ed8] font-bold mb-1">
              Ticks Tickets Box Office
            </p>
            <h1 className="text-2xl md:text-3xl font-bold text-slate-900 mb-2">
              Live Events, Concerts &amp; Passes
            </h1>
            <p className="text-sm text-slate-600 max-w-xl mb-5">
              Compare ticket tiers, check out in seconds, and get instant
              scannable QR passes in My Tickets.
            </p>
            <div className="flex flex-wrap gap-2.5">
              <Link
                to="/organizers"
                className="text-xs font-semibold bg-[#1d4ed8] hover:bg-[#1e40af] text-white px-4 py-2 rounded-[4px]"
              >
                Host an Event
              </Link>
              <Link
                to="/dashboard/tickets"
                className="text-xs font-semibold bg-white hover:bg-slate-100 border border-slate-300 text-slate-900 px-4 py-2 rounded-[4px]"
              >
                View My Tickets
              </Link>
            </div>
          </div>
          <div
            role="img"
            aria-label="Live event crowd"
            className="hidden md:block h-52 border-l border-slate-200 bg-slate-100 bg-[url('/organizers-landing-hero.png')] bg-cover bg-center"
          />
        </div>
      </div>

      {/* Results Bar */}
      <div className="max-w-[1440px] mx-auto px-4 py-4">
        <div className="border-b border-slate-200 pb-2.5 flex items-center justify-between text-xs text-slate-600">
          <span>
            {publishedEvents ? (
              <>
                <strong className="text-slate-900">
                  {publishedEvents.totalElements}
                </strong>{" "}
                published event
                {publishedEvents.totalElements === 1 ? "" : "s"} available
              </>
            ) : (
              "Browse all published events"
            )}
          </span>
          <Link
            to="/organizers"
            className="text-[#1d4ed8] hover:underline font-medium"
          >
            Selling tickets? Organizer Portal &rsaquo;
          </Link>
        </div>
      </div>

      {/* Error Box */}
      {error && (
        <div className="max-w-[1440px] mx-auto px-4 mb-4">
          <div className="bg-red-50 border border-red-200 border-l-4 border-l-[#b91c1c] rounded-[4px] p-4 flex items-start justify-between gap-4">
            <div className="flex items-start gap-2.5">
              <AlertCircle className="h-5 w-5 text-[#b91c1c] shrink-0 mt-0.5" />
              <div>
                <h2 className="text-sm font-bold text-[#b91c1c]">
                  There was a problem loading events
                </h2>
                <p className="text-xs text-slate-800 mt-0.5">{error}</p>
              </div>
            </div>
            <button
              type="button"
              onClick={refreshPublishedEvents}
              className="text-xs font-medium bg-white hover:bg-slate-50 border border-slate-300 px-3 py-1 rounded-[4px] cursor-pointer shrink-0"
            >
              Retry
            </button>
          </div>
        </div>
      )}

      {/* Event Catalog Grid */}
      <main className="max-w-[1440px] mx-auto px-4 pb-12">
        {publishedEvents && publishedEvents.content.length === 0 ? (
          <div className="bg-slate-50 border border-slate-200 rounded-[4px] p-8 text-center text-sm text-slate-600">
            {query.trim().length > 0
              ? "No published events match your search."
              : "No published events are currently available."}
          </div>
        ) : (
          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
            {publishedEvents?.content?.map((publishedEvent) => (
              <PublishedEventCard
                publishedEvent={publishedEvent}
                key={publishedEvent.id}
              />
            ))}
          </div>
        )}

        {publishedEvents && publishedEvents.totalPages > 0 && (
          <div className="w-full flex justify-center pt-6">
            <SimplePagination
              pagination={publishedEvents}
              onPageChange={setPage}
            />
          </div>
        )}
      </main>
    </div>
  );
};

export default AttendeeLandingPage;
