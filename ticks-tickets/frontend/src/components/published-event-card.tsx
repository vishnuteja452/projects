import { PublishedEventSummary } from "@/domain/domain";
import { formatSafeDate } from "@/lib/utils";
import { Calendar, MapPin } from "lucide-react";
import { Link } from "react-router";
import RandomEventImage from "./random-event-image";

interface PublishedEventCardProperties {
  publishedEvent: PublishedEventSummary;
}

const PublishedEventCard: React.FC<PublishedEventCardProperties> = ({
  publishedEvent,
}) => {
  return (
    <div className="bg-white border border-slate-200 rounded-[4px] flex flex-col overflow-hidden hover:border-slate-400">
      <Link to={`/events/${publishedEvent.id}`} className="block bg-slate-100">
        <div className="h-[175px] overflow-hidden border-b border-slate-200">
          <RandomEventImage />
        </div>
      </Link>

      <div className="p-3.5 flex-1 flex flex-col justify-between gap-3">
        <div className="space-y-1.5">
          <Link
            to={`/events/${publishedEvent.id}`}
            className="text-base font-semibold text-slate-900 hover:text-[#1d4ed8] line-clamp-2 leading-snug block"
          >
            {publishedEvent.name}
          </Link>

          <div className="flex items-center gap-1.5 text-xs text-slate-600">
            <MapPin className="w-3.5 h-3.5 shrink-0 text-slate-500" />
            <span className="truncate">{publishedEvent.venue}</span>
          </div>

          <div className="flex items-center gap-1.5 text-xs text-slate-600">
            <Calendar className="w-3.5 h-3.5 shrink-0 text-slate-500" />
            {publishedEvent.start && publishedEvent.end ? (
              <span className="truncate">
                {formatSafeDate(publishedEvent.start, "PP")} -{" "}
                {formatSafeDate(publishedEvent.end, "PP")}
              </span>
            ) : (
              <span>Dates TBD</span>
            )}
          </div>
        </div>

        <div className="pt-2.5 border-t border-slate-100 flex items-center justify-between gap-2">
          <span className="text-[11px] font-semibold text-[#15803d]">
            Instant QR Pass
          </span>
          <Link
            to={`/events/${publishedEvent.id}`}
            className="text-xs font-semibold bg-[#1d4ed8] hover:bg-[#1e40af] text-white px-3 py-1.5 rounded-[4px]"
          >
            Get Tickets
          </Link>
        </div>
      </div>
    </div>
  );
};

export default PublishedEventCard;
