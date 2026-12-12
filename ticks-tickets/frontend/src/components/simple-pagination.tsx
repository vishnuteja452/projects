import { SpringBootPagination } from "@/domain/domain";
import { ChevronLeft, ChevronRight } from "lucide-react";

interface SimplePaginationProps<T> {
  pagination: SpringBootPagination<T>;
  onPageChange: (page: number) => void;
}

export function SimplePagination<T>({
  pagination,
  onPageChange,
}: SimplePaginationProps<T>) {
  const currentPage = pagination.number;
  const totalPages = Math.max(pagination.totalPages, 1);

  return (
    <div className="inline-flex items-center border border-slate-300 bg-white rounded-[4px] overflow-hidden text-sm">
      <button
        type="button"
        onClick={() => onPageChange(currentPage - 1)}
        disabled={pagination.first}
        className="px-3 py-1.5 flex items-center gap-1 border-r border-slate-300 text-slate-900 hover:bg-slate-50 disabled:opacity-40 disabled:cursor-not-allowed cursor-pointer"
      >
        <ChevronLeft className="h-4 w-4" />
        Previous
      </button>
      <div className="px-4 py-1.5 text-xs text-slate-600 font-medium">
        Page {currentPage + 1} of {totalPages}
      </div>
      <button
        type="button"
        onClick={() => onPageChange(currentPage + 1)}
        disabled={pagination.last}
        className="px-3 py-1.5 flex items-center gap-1 border-l border-slate-300 text-slate-900 hover:bg-slate-50 disabled:opacity-40 disabled:cursor-not-allowed cursor-pointer"
      >
        Next
        <ChevronRight className="h-4 w-4" />
      </button>
    </div>
  );
}
