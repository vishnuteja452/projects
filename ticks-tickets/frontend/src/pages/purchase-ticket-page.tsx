import NavBar from "@/components/nav-bar";
import { PublishedEventDetails } from "@/domain/domain";
import { createCheckoutSession, getPublishedEvent } from "@/lib/api";
import { AlertCircle, CheckCircle, Lock, ShieldCheck } from "lucide-react";
import { useEffect, useState } from "react";
import { useAuth } from "react-oidc-context";
import { Link, useNavigate, useParams, useSearchParams } from "react-router";

const PurchaseTicketPage: React.FC = () => {
  const { eventId, ticketTypeId } = useParams();
  const [searchParams] = useSearchParams();
  const { isLoading, user } = useAuth();
  const navigate = useNavigate();

  const paymentParam = searchParams.get("payment");
  const isPaymentSuccess = paymentParam === "success";
  const isPaymentCancelled = paymentParam === "cancelled";

  const [publishedEvent, setPublishedEvent] = useState<
    PublishedEventDetails | undefined
  >();
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [error, setError] = useState<string | undefined>();

  useEffect(() => {
    if (!eventId) {
      return;
    }
    getPublishedEvent(eventId)
      .then(setPublishedEvent)
      .catch(() => {
        // Checkout still works with IDs even if summary fetch fails
      });
  }, [eventId]);

  useEffect(() => {
    if (!isPaymentSuccess) {
      return;
    }
    const timer = setTimeout(() => {
      navigate("/dashboard/tickets");
    }, 3000);

    return () => clearTimeout(timer);
  }, [isPaymentSuccess, navigate]);

  const selectedTier = publishedEvent?.ticketTypes?.find(
    (t) => t.id === ticketTypeId,
  );

  const handleCheckout = async () => {
    if (
      isLoading ||
      isSubmitting ||
      !user?.access_token ||
      !eventId ||
      !ticketTypeId
    ) {
      return;
    }

    try {
      setIsSubmitting(true);
      setError(undefined);
      const session = await createCheckoutSession(
        user.access_token,
        eventId,
        ticketTypeId,
      );
      window.location.href = session.checkoutUrl;
    } catch (err) {
      if (err instanceof Error) {
        setError(err.message);
      } else if (typeof err === "string") {
        setError(err);
      } else {
        setError("Unable to start Stripe Checkout");
      }
      setIsSubmitting(false);
    }
  };

  if (isPaymentSuccess) {
    return (
      <div className="bg-white min-h-screen text-slate-900 flex flex-col">
        <NavBar />
        <div className="flex-1 flex items-center justify-center p-4">
          <div className="max-w-md w-full bg-slate-50 p-6 rounded-[4px] border border-slate-200 border-l-4 border-l-[#15803d] space-y-3">
            <div className="flex items-center gap-2 text-[#15803d]">
              <CheckCircle className="h-6 w-6" />
              <h2 className="text-lg font-bold">Payment successful</h2>
            </div>
            <p className="text-sm text-slate-800">
              Your Ticks Tickets payment is complete and your QR pass is being
              prepared in{" "}
              <Link
                to="/dashboard/tickets"
                className="text-[#1d4ed8] hover:underline font-medium"
              >
                My Tickets
              </Link>
              .
            </p>
            <p className="text-xs text-slate-500">
              Redirecting to My Tickets shortly...
            </p>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="bg-white min-h-screen text-slate-900">
      <NavBar />
      <div className="max-w-md mx-auto py-10 px-4">
        <div className="bg-white border-slate-300 border rounded-[4px] space-y-4 p-6">
          <div className="flex items-center justify-between border-b border-slate-200 pb-3">
            <h1 className="text-xl font-bold">Ticks Tickets Checkout</h1>
            <span className="inline-flex items-center gap-1 text-xs text-slate-500">
              <Lock className="h-3.5 w-3.5" />
              Secure Pay
            </span>
          </div>

          {isPaymentCancelled && (
            <div className="border border-amber-300 border-l-4 border-l-amber-600 rounded-[4px] p-3 bg-amber-50 text-xs text-amber-900">
              Checkout was cancelled. No payment was taken — you can try again
              below.
            </div>
          )}

          {error && (
            <div className="border border-red-200 border-l-4 border-l-[#b91c1c] rounded-[4px] p-3 bg-red-50 flex items-start gap-2">
              <AlertCircle className="h-4 w-4 text-[#b91c1c] shrink-0 mt-0.5" />
              <div className="text-[#b91c1c] text-xs">
                <strong>Error:</strong> {error}
              </div>
            </div>
          )}

          <div className="bg-slate-50 border border-slate-200 rounded-[4px] p-4 space-y-2 text-sm">
            <div className="flex justify-between">
              <span className="text-slate-600">Event</span>
              <span className="font-semibold text-right">
                {publishedEvent?.name || "Selected Event"}
              </span>
            </div>
            {publishedEvent?.venue && (
              <div className="flex justify-between">
                <span className="text-slate-600">Venue</span>
                <span className="text-slate-800 text-right">
                  {publishedEvent.venue}
                </span>
              </div>
            )}
            <div className="flex justify-between">
              <span className="text-slate-600">Ticket Tier</span>
              <span className="font-semibold">
                {selectedTier?.name || "Selected Tier"}
              </span>
            </div>
            <div className="border-t border-slate-200 pt-2 flex justify-between text-base font-bold">
              <span>Total</span>
              <span className="text-[#1d4ed8]">
                {selectedTier ? `$${selectedTier.price}` : "Calculated at Stripe"}
              </span>
            </div>
          </div>

          <button
            type="button"
            disabled={isSubmitting || isLoading}
            className="w-full bg-[#1d4ed8] hover:bg-[#1e40af] text-white font-semibold text-sm py-2.5 rounded-[4px] cursor-pointer disabled:opacity-50"
            onClick={handleCheckout}
          >
            {isSubmitting ? "Processing checkout..." : "Pay & Get Ticket"}
          </button>

          <div className="text-slate-500 text-[11px] flex items-center justify-center gap-1.5 text-center">
            <ShieldCheck className="h-3.5 w-3.5 text-[#15803d]" />
            <span>
              Redirects to Stripe when configured, or completes via local demo
              checkout.
            </span>
          </div>
        </div>
      </div>
    </div>
  );
};

export default PurchaseTicketPage;
