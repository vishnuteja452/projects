import NavBar from "@/components/nav-bar";
import { Input } from "@/components/ui/input";
import { useState } from "react";
import { Scanner } from "@yudiel/react-qr-scanner";
import {
  TicketValidationMethod,
  TicketValidationStatus,
} from "@/domain/domain";
import { AlertCircle, Check, X } from "lucide-react";
import { validateTicket } from "@/lib/api";
import { useAuth } from "react-oidc-context";

const DashboardValidateQrPage: React.FC = () => {
  const { isLoading, user } = useAuth();
  const [isManual, setIsManual] = useState(false);
  const [data, setData] = useState<string | undefined>();
  const [error, setError] = useState<string | undefined>();
  const [validationStatus, setValidationStatus] = useState<
    TicketValidationStatus | undefined
  >();

  const handleReset = () => {
    setIsManual(false);
    setData(undefined);
    setError(undefined);
    setValidationStatus(undefined);
  };

  const handleError = (err: unknown) => {
    if (err instanceof Error) {
      setError(err.message);
    } else if (typeof err === "string") {
      setError(err);
    } else {
      setError("An unknown error occurred");
    }
  };

  const handleValidate = async (id: string, method: TicketValidationMethod) => {
    if (!user?.access_token) {
      return;
    }
    try {
      setError(undefined);
      const response = await validateTicket(user.access_token, {
        id,
        method,
      });
      setValidationStatus(response.status);
    } catch (err) {
      handleError(err);
    }
  };

  if (isLoading || !user?.access_token) {
    return (
      <div className="min-h-screen bg-white text-slate-900 flex flex-col">
        <NavBar />
        <div className="flex-1 flex items-center justify-center text-sm">
          Loading scanner...
        </div>
      </div>
    );
  }

  return (
    <div className="min-h-screen bg-white text-slate-900 flex flex-col">
      <NavBar />
      <div className="flex-1 flex justify-center items-center p-4">
        <div className="border border-slate-300 bg-white rounded-[4px] max-w-sm w-full p-5 space-y-4">
          <div className="border-b border-slate-200 pb-2">
            <h1 className="text-base font-bold">
              Ticks Tickets Gate Validation
            </h1>
            <p className="text-xs text-slate-500">
              Scan QR pass or enter pass ID manually
            </p>
          </div>

          {error && (
            <div className="border border-red-200 border-l-4 border-l-[#b91c1c] bg-red-50 p-3 rounded-[4px] flex items-start gap-2">
              <AlertCircle className="h-4 w-4 text-[#b91c1c] shrink-0 mt-0.5" />
              <div className="text-xs text-[#b91c1c]">{error}</div>
            </div>
          )}

          {/* Scanner Viewport */}
          <div className="rounded-[4px] overflow-hidden relative border border-slate-300 bg-slate-900">
            <Scanner
              key={`scanner-${data}-${validationStatus}`}
              onScan={(result) => {
                if (result && result.length > 0) {
                  const qrCodeId = result[0].rawValue;
                  setData(qrCodeId);
                  handleValidate(qrCodeId, TicketValidationMethod.QR_SCAN);
                }
              }}
              onError={handleError}
            />

            {validationStatus && (
              <div className="absolute inset-0 flex items-center justify-center bg-black/60">
                {validationStatus === TicketValidationStatus.VALID ? (
                  <div className="bg-[#15803d] text-white rounded-full p-4">
                    <Check className="w-16 h-16" />
                  </div>
                ) : (
                  <div className="bg-[#b91c1c] text-white rounded-full p-4">
                    <X className="w-16 h-16" />
                  </div>
                )}
              </div>
            )}
          </div>

          {isManual ? (
            <div className="space-y-3">
              <Input
                placeholder="Enter Ticket / QR ID"
                className="w-full bg-white border-slate-300 text-slate-900 rounded-[4px]"
                onChange={(e) => setData(e.target.value)}
              />
              <button
                type="button"
                className="w-full bg-[#1d4ed8] hover:bg-[#1e40af] text-white font-semibold text-sm py-2 rounded-[4px] cursor-pointer"
                onClick={() =>
                  handleValidate(data || "", TicketValidationMethod.MANUAL)
                }
              >
                Validate Pass
              </button>
            </div>
          ) : (
            <div className="space-y-3">
              <div className="border border-slate-300 bg-slate-50 h-10 rounded-[4px] font-mono text-xs flex justify-center items-center px-3 truncate">
                <span>{data || "Ready to scan QR code"}</span>
              </div>
              <button
                type="button"
                className="w-full bg-white hover:bg-slate-50 border border-slate-300 text-slate-900 text-sm font-medium py-2 rounded-[4px] cursor-pointer"
                onClick={() => setIsManual(true)}
              >
                Manual Entry
              </button>
            </div>
          )}

          <button
            type="button"
            className="w-full bg-slate-100 hover:bg-slate-200 border border-slate-300 text-slate-800 text-sm font-medium py-2 rounded-[4px] cursor-pointer"
            onClick={handleReset}
          >
            Reset
          </button>
        </div>
      </div>
    </div>
  );
};

export default DashboardValidateQrPage;
