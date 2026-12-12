import { useAuth } from "react-oidc-context";
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from "./ui/dropdown-menu";
import { ChevronDown, LogOut, QrCode, Search, Ticket } from "lucide-react";
import { useRoles } from "@/hooks/use-roles";
import { Link } from "react-router";
import { useState } from "react";

interface NavBarProps {
  searchValue?: string;
  onSearchChange?: (val: string) => void;
  onSearchSubmit?: () => void;
}

const NavBar: React.FC<NavBarProps> = ({
  searchValue,
  onSearchChange,
  onSearchSubmit,
}) => {
  const { user, isAuthenticated, signinRedirect, signoutRedirect } = useAuth();
  const { isOrganizer, isStaff } = useRoles();
  const [localSearch, setLocalSearch] = useState("");

  const currentSearch =
    searchValue !== undefined ? searchValue : localSearch;

  const handleSearchInput = (value: string) => {
    if (onSearchChange) {
      onSearchChange(value);
    } else {
      setLocalSearch(value);
    }
  };

  const handleFormSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (onSearchSubmit) {
      onSearchSubmit();
    }
  };

  return (
    <header className="w-full bg-white">
      {/* Main white header */}
      <div className="border-b border-slate-200">
        <div className="max-w-[1440px] mx-auto px-4 py-3 flex flex-wrap items-center gap-3 md:gap-6">
          {/* Logo */}
          <Link
            to="/"
            className="flex items-center gap-2 px-1 py-0.5 shrink-0"
          >
            <div className="h-8 w-8 bg-[#1d4ed8] text-white rounded-[4px] flex items-center justify-center">
              <Ticket className="h-4 w-4" />
            </div>
            <span className="text-lg font-bold tracking-tight text-slate-900">
              Ticks <span className="text-[#1d4ed8]">Tickets</span>
            </span>
          </Link>

          {/* Search bar */}
          {onSearchSubmit ? (
            <form
              onSubmit={handleFormSubmit}
              className="flex-1 min-w-[200px] flex h-10 border border-slate-300 rounded-[4px] overflow-hidden focus-within:border-[#1d4ed8] focus-within:ring-1 focus-within:ring-[#1d4ed8]"
            >
              <input
                type="text"
                placeholder="Search events or venues..."
                value={currentSearch}
                onChange={(e) => handleSearchInput(e.target.value)}
                className="flex-1 min-w-0 bg-white text-slate-900 px-3 text-sm outline-none placeholder:text-slate-500"
              />
              <button
                type="submit"
                aria-label="Search"
                className="bg-[#1d4ed8] hover:bg-[#1e40af] text-white px-4 flex items-center justify-center gap-1.5 text-sm font-medium cursor-pointer shrink-0"
              >
                <Search className="h-4 w-4" />
                <span className="hidden sm:inline">Search</span>
              </button>
            </form>
          ) : (
            <div className="flex-1" />
          )}

          {/* Account & Tickets */}
          <div className="flex items-center gap-3 shrink-0">
            <Link
              to="/dashboard/tickets"
              className="text-xs font-semibold text-slate-700 hover:text-[#1d4ed8] hidden sm:inline-block px-2 py-1.5"
            >
              My Tickets
            </Link>

            {isAuthenticated ? (
              <DropdownMenu>
                <DropdownMenuTrigger className="px-3 py-1.5 border border-slate-300 bg-slate-50 hover:bg-slate-100 rounded-[4px] text-left cursor-pointer focus:outline-none flex items-center gap-1.5 text-xs font-semibold text-slate-900">
                  <span>
                    {user?.profile?.preferred_username || "Account"}
                  </span>
                  <ChevronDown className="h-3.5 w-3.5 text-slate-500" />
                </DropdownMenuTrigger>
                <DropdownMenuContent
                  className="w-56 bg-white border-slate-200 text-slate-900 rounded-[4px]"
                  align="end"
                >
                  <DropdownMenuLabel className="font-normal">
                    <p className="text-sm font-bold">
                      {user?.profile?.preferred_username}
                    </p>
                    <p className="text-xs text-slate-500">
                      {user?.profile?.email}
                    </p>
                  </DropdownMenuLabel>
                  <DropdownMenuSeparator className="bg-slate-200" />
                  <DropdownMenuItem
                    className="cursor-pointer focus:bg-slate-100"
                    asChild
                  >
                    <Link to="/dashboard/tickets">My Tickets</Link>
                  </DropdownMenuItem>
                  {isOrganizer && (
                    <DropdownMenuItem
                      className="cursor-pointer focus:bg-slate-100"
                      asChild
                    >
                      <Link to="/dashboard/events">Organizer Dashboard</Link>
                    </DropdownMenuItem>
                  )}
                  {isStaff && (
                    <DropdownMenuItem
                      className="cursor-pointer focus:bg-slate-100"
                      asChild
                    >
                      <Link to="/dashboard/validate-qr">Gate Scanner</Link>
                    </DropdownMenuItem>
                  )}
                  <DropdownMenuSeparator className="bg-slate-200" />
                  <DropdownMenuItem
                    className="cursor-pointer text-[#b91c1c] focus:bg-slate-100"
                    onClick={() => signoutRedirect()}
                  >
                    <LogOut className="h-4 w-4 mr-2" />
                    <span>Sign Out</span>
                  </DropdownMenuItem>
                </DropdownMenuContent>
              </DropdownMenu>
            ) : (
              <button
                type="button"
                onClick={() => signinRedirect()}
                className="px-4 py-1.5 bg-[#1d4ed8] hover:bg-[#1e40af] text-white rounded-[4px] text-xs font-semibold cursor-pointer"
              >
                Sign In
              </button>
            )}
          </div>
        </div>
      </div>

      {/* Clean light sub-nav strip */}
      <nav className="bg-slate-50 border-b border-slate-200 text-slate-700 text-xs md:text-sm">
        <div className="max-w-[1440px] mx-auto px-4 py-2 flex items-center gap-5 overflow-x-auto whitespace-nowrap">
          <Link to="/" className="hover:text-[#1d4ed8] font-medium">
            All Events
          </Link>
          <Link to="/organizers" className="hover:text-[#1d4ed8]">
            For Organizers
          </Link>
          <Link to="/dashboard/tickets" className="hover:text-[#1d4ed8]">
            My Tickets
          </Link>
          {isOrganizer && (
            <Link
              to="/dashboard/events"
              className="hover:text-[#1d4ed8] text-[#1d4ed8] font-semibold"
            >
              Manage Events
            </Link>
          )}
          {isStaff && (
            <Link
              to="/dashboard/validate-qr"
              className="hover:text-[#1d4ed8] flex items-center gap-1 text-[#1d4ed8] font-semibold"
            >
              <QrCode className="h-3.5 w-3.5" />
              Gate Scanner
            </Link>
          )}
        </div>
      </nav>
    </header>
  );
};

export default NavBar;
