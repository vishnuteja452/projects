import { useRoles } from "@/hooks/use-roles";
import { Navigate } from "react-router";

const DashboardPage: React.FC = () => {
  const { isLoading, isOrganizer, isStaff } = useRoles();

  if (isLoading) {
    return (
      <div className="min-h-screen bg-white text-slate-900 flex items-center justify-center text-sm">
        Loading account...
      </div>
    );
  }

  if (isOrganizer) {
    return <Navigate to="/dashboard/events" replace />;
  }

  if (isStaff) {
    return <Navigate to="/dashboard/validate-qr" replace />;
  }

  return <Navigate to="/dashboard/tickets" replace />;
};

export default DashboardPage;
