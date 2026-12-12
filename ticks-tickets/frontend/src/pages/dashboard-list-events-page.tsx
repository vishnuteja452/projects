import NavBar from "@/components/nav-bar";
import { SimplePagination } from "@/components/simple-pagination";
import {
  AlertDialog,
  AlertDialogAction,
  AlertDialogCancel,
  AlertDialogContent,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogHeader,
  AlertDialogTitle,
} from "@/components/ui/alert-dialog";
import {
  EventSummary,
  EventStatusEnum,
  SpringBootPagination,
} from "@/domain/domain";
import { deleteEvent, listEvents } from "@/lib/api";
import {
  AlertCircle,
  Calendar,
  Clock,
  Edit,
  MapPin,
  Plus,
  Tag,
  Trash,
} from "lucide-react";
import { useEffect, useState } from "react";
import { useAuth } from "react-oidc-context";
import { Link } from "react-router";

const DashboardListEventsPage: React.FC = () => {
  const { isLoading, user } = useAuth();
  const [events, setEvents] = useState<
    SpringBootPagination<EventSummary> | undefined
  >();
  const [error, setError] = useState<string | undefined>();
  const [deleteEventError, setDeleteEventError] = useState<
    string | undefined
  >();

  const [page, setPage] = useState(0);
  const [dialogOpen, setDialogOpen] = useState(false);
  const [eventToDelete, setEventToDelete] = useState<
    EventSummary | undefined
  >();

  useEffect(() => {
    if (isLoading || !user?.access_token) {
      return;
    }
    refreshEvents(user.access_token);
  }, [isLoading, user, page]);

  const refreshEvents = async (accessToken: string) => {
    try {
      setEvents(await listEvents(accessToken, page));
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

  const formatDate = (date?: Date) => {
    if (!date) {
      return "TBD";
    }
    return new Date(date).toLocaleDateString("en-US", {
      day: "numeric",
      month: "short",
      year: "numeric",
    });
  };

  const formatTime = (date?: Date) => {
    if (!date) {
      return "";
    }
    return new Date(date).toLocaleTimeString("en-US", {
      hour: "2-digit",
      minute: "2-digit",
    });
  };

  const formatStatusBadge = (status: EventStatusEnum) => {
    switch (status) {
      case EventStatusEnum.DRAFT:
        return "bg-slate-100 text-slate-700 border border-slate-300";
      case EventStatusEnum.PUBLISHED:
        return "bg-green-50 text-[#15803d] border border-green-200";
      case EventStatusEnum.CANCELLED:
        return "bg-red-50 text-[#b91c1c] border border-red-200";
      case EventStatusEnum.COMPLETED:
        return "bg-blue-50 text-[#1d4ed8] border border-blue-200";
      default:
        return "bg-slate-100 text-slate-700";
    }
  };

  const handleOpenDeleteEventDialog = (eventToDelete: EventSummary) => {
    setEventToDelete(eventToDelete);
    setDialogOpen(true);
  };

  const handleCancelDeleteEventDialog = () => {
    setEventToDelete(undefined);
    setDialogOpen(false);
  };

  const handleDeleteEvent = async () => {
    if (!eventToDelete || isLoading || !user?.access_token) {
      return;
    }

    try {
      setDeleteEventError(undefined);
      await deleteEvent(user.access_token, eventToDelete.id);
      setEventToDelete(undefined);
      setDialogOpen(false);
      refreshEvents(user.access_token);
    } catch (err) {
      if (err instanceof Error) {
        setDeleteEventError(err.message);
      } else if (typeof err === "string") {
        setDeleteEventError(err);
      } else {
        setDeleteEventError("An unknown error has occurred");
      }
    }
  };

  if (error) {
    return (
      <div className="min-h-screen bg-white text-slate-900">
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
        {/* Title */}
        <div className="py-6 flex justify-between items-center gap-4 border-b border-slate-200 mb-5">
          <div>
            <h1 className="text-2xl font-bold">Manage Events</h1>
            <p className="text-slate-500 text-xs">
              Ticks Tickets Organizer Portal — Events you have created
            </p>
          </div>
          <Link to="/dashboard/events/create">
            <button
              type="button"
              className="bg-[#1d4ed8] hover:bg-[#1e40af] text-white text-sm font-semibold px-4 py-2 rounded-[4px] inline-flex items-center gap-1.5 cursor-pointer"
            >
              <Plus className="h-4 w-4" />
              Create Event
            </button>
          </Link>
        </div>

        {/* Event Cards */}
        <div className="space-y-3">
          {events?.content.map((eventItem) => (
            <div
              key={eventItem.id}
              className="bg-white border border-slate-300 rounded-[4px] overflow-hidden"
            >
              <div className="bg-slate-50 border-b border-slate-200 px-4 py-2.5 flex justify-between items-center gap-3">
                <h3 className="font-bold text-base">{eventItem.name}</h3>
                <span
                  className={`px-2 py-0.5 rounded-[2px] text-[11px] font-bold ${formatStatusBadge(eventItem.status)}`}
                >
                  {eventItem.status}
                </span>
              </div>

              <div className="p-4 grid grid-cols-1 sm:grid-cols-2 gap-3 text-sm">
                <div className="flex space-x-2.5">
                  <Calendar className="h-4 w-4 text-slate-500 mt-0.5 shrink-0" />
                  <div>
                    <p className="font-medium text-xs">
                      {formatDate(eventItem.start)} to{" "}
                      {formatDate(eventItem.end)}
                    </p>
                    <p className="text-slate-500 text-xs">
                      {formatTime(eventItem.start)} -{" "}
                      {formatTime(eventItem.end)}
                    </p>
                  </div>
                </div>

                <div className="flex space-x-2.5">
                  <Clock className="h-4 w-4 text-slate-500 mt-0.5 shrink-0" />
                  <div>
                    <h4 className="font-bold text-xs">Sales Window</h4>
                    <p className="text-slate-500 text-xs">
                      {formatDate(eventItem.salesStart)} to{" "}
                      {formatDate(eventItem.salesEnd)}
                    </p>
                  </div>
                </div>

                <div className="flex space-x-2.5">
                  <MapPin className="h-4 w-4 text-slate-500 mt-0.5 shrink-0" />
                  <p className="text-xs">{eventItem.venue}</p>
                </div>

                <div className="flex items-start space-x-2.5">
                  <Tag className="h-4 w-4 text-slate-500 mt-0.5 shrink-0" />
                  <div>
                    <h4 className="font-bold text-xs">Ticket Tiers</h4>
                    <ul className="mt-0.5 space-y-0.5">
                      {eventItem.ticketTypes.map((ticketType) => (
                        <li
                          key={ticketType.id}
                          className="flex gap-2 text-xs text-slate-600"
                        >
                          <span>{ticketType.name}:</span>
                          <span className="text-[#1d4ed8] font-bold">
                            ${ticketType.price}
                          </span>
                        </li>
                      ))}
                    </ul>
                  </div>
                </div>
              </div>

              <div className="border-t border-slate-200 px-4 py-2.5 flex justify-end gap-2 bg-slate-50">
                <Link to={`/dashboard/events/update/${eventItem.id}`}>
                  <button
                    type="button"
                    className="bg-white hover:bg-slate-100 border border-slate-300 text-slate-900 text-xs font-medium px-3 py-1.5 rounded-[4px] inline-flex items-center gap-1 cursor-pointer"
                  >
                    <Edit className="h-3.5 w-3.5" />
                    Edit
                  </button>
                </Link>
                <button
                  type="button"
                  className="bg-white hover:bg-red-50 border border-slate-300 text-[#b91c1c] text-xs font-medium px-3 py-1.5 rounded-[4px] inline-flex items-center gap-1 cursor-pointer"
                  onClick={() => handleOpenDeleteEventDialog(eventItem)}
                >
                  <Trash className="h-3.5 w-3.5" />
                  Delete
                </button>
              </div>
            </div>
          ))}
        </div>
      </div>

      <div className="flex justify-center py-8">
        {events && events.totalPages > 0 && (
          <SimplePagination pagination={events} onPageChange={setPage} />
        )}
      </div>

      <AlertDialog open={dialogOpen}>
        <AlertDialogContent className="bg-white border-slate-300 text-slate-900 rounded-[4px]">
          <AlertDialogHeader>
            <AlertDialogTitle>Delete event?</AlertDialogTitle>
            <AlertDialogDescription className="text-slate-600">
              This will delete &apos;{eventToDelete?.name}&apos; and cannot be
              undone.
            </AlertDialogDescription>
          </AlertDialogHeader>
          {deleteEventError && (
            <div className="border border-red-200 bg-red-50 p-3 text-xs text-[#b91c1c] rounded-[4px]">
              {deleteEventError}
            </div>
          )}
          <AlertDialogFooter>
            <AlertDialogCancel
              className="bg-white border-slate-300 text-slate-900 hover:bg-slate-100"
              onClick={handleCancelDeleteEventDialog}
            >
              Cancel
            </AlertDialogCancel>
            <AlertDialogAction
              className="bg-[#b91c1c] hover:bg-red-800 text-white"
              onClick={() => handleDeleteEvent()}
            >
              Delete
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>
    </div>
  );
};

export default DashboardListEventsPage;
