import {
  ConfirmCheckoutSessionResponse,
  CreateCheckoutSessionResponse,
  CreateEventRequest,
  EventDetails,
  EventSummary,
  isErrorResponse,
  PublishedEventDetails,
  PublishedEventSummary,
  SpringBootPagination,
  TicketDetails,
  TicketSummary,
  TicketValidationRequest,
  TicketValidationResponse,
  UpdateEventRequest,
} from "@/domain/domain";

const API_BASE = (import.meta.env.VITE_API_BASE_URL || "").replace(/\/$/, "");
const apiUrl = (path: string) => `${API_BASE}${path}`;

const parseResponseBody = async (response: Response): Promise<unknown> => {
  const rawText = await response.text();
  if (!rawText) {
    return null;
  }

  const contentType = response.headers.get("content-type") ?? "";
  if (!contentType.includes("application/json")) {
    try {
      return JSON.parse(rawText);
    } catch {
      return rawText;
    }
  }

  try {
    return JSON.parse(rawText);
  } catch {
    return rawText;
  }
};

const throwApiError = (response: Response, body: unknown): never => {
  if (isErrorResponse(body)) {
    throw new Error(body.error);
  }
  if (typeof body === "string" && body.trimStart().startsWith("<")) {
    throw new Error(
      `API request to ${response.url || "backend"} returned HTML (${response.status || "unexpected response"}). Make sure the Spring Boot backend is running on port 8080.`,
    );
  }
  if (body !== null && typeof body === "object") {
    console.error(JSON.stringify(body));
  }
  throw new Error(
    `Request failed (${response.status} ${response.statusText || "Unknown error"})`,
  );
};

const parseJsonResponse = async <T>(response: Response): Promise<T> => {
  const body = await parseResponseBody(response);
  if (!response.ok) {
    throwApiError(response, body);
  }
  if (typeof body === "string") {
    throwApiError(response, body);
  }
  return body as T;
};

const ensureOkResponse = async (response: Response): Promise<void> => {
  if (response.ok) {
    return;
  }
  const body = await parseResponseBody(response);
  throwApiError(response, body);
};

export const createEvent = async (
  accessToken: string,
  request: CreateEventRequest,
): Promise<void> => {
  const response = await fetch(apiUrl("/api/v1/events"), {
    method: "POST",
    headers: {
      Authorization: `Bearer ${accessToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify(request),
  });

  await ensureOkResponse(response);
};

export const updateEvent = async (
  accessToken: string,
  id: string,
  request: UpdateEventRequest,
): Promise<void> => {
  const response = await fetch(apiUrl(`/api/v1/events/${id}`), {
    method: "PUT",
    headers: {
      Authorization: `Bearer ${accessToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify(request),
  });

  await ensureOkResponse(response);
};

export const listEvents = async (
  accessToken: string,
  page: number,
): Promise<SpringBootPagination<EventSummary>> => {
  const response = await fetch(apiUrl(`/api/v1/events?page=${page}&size=2`), {
    method: "GET",
    headers: {
      Authorization: `Bearer ${accessToken}`,
      "Content-Type": "application/json",
    },
  });

  return parseJsonResponse<SpringBootPagination<EventSummary>>(response);
};

export const getEvent = async (
  accessToken: string,
  id: string,
): Promise<EventDetails> => {
  const response = await fetch(apiUrl(`/api/v1/events/${id}`), {
    method: "GET",
    headers: {
      Authorization: `Bearer ${accessToken}`,
      "Content-Type": "application/json",
    },
  });

  return parseJsonResponse<EventDetails>(response);
};

export const deleteEvent = async (
  accessToken: string,
  id: string,
): Promise<void> => {
  const response = await fetch(apiUrl(`/api/v1/events/${id}`), {
    method: "DELETE",
    headers: {
      Authorization: `Bearer ${accessToken}`,
      "Content-Type": "application/json",
    },
  });

  await ensureOkResponse(response);
};

export const listPublishedEvents = async (
  page: number,
): Promise<SpringBootPagination<PublishedEventSummary>> => {
  const response = await fetch(apiUrl(`/api/v1/published-events?page=${page}&size=4`), {
    method: "GET",
    headers: {
      "Content-Type": "application/json",
    },
  });

  return parseJsonResponse<SpringBootPagination<PublishedEventSummary>>(
    response,
  );
};

export const searchPublishedEvents = async (
  query: string,
  page: number,
): Promise<SpringBootPagination<PublishedEventSummary>> => {
  const response = await fetch(
    apiUrl(`/api/v1/published-events?q=${encodeURIComponent(query)}&page=${page}&size=4`),
    {
      method: "GET",
      headers: {
        "Content-Type": "application/json",
      },
    },
  );

  return parseJsonResponse<SpringBootPagination<PublishedEventSummary>>(
    response,
  );
};

export const getPublishedEvent = async (
  id: string,
): Promise<PublishedEventDetails> => {
  const response = await fetch(apiUrl(`/api/v1/published-events/${id}`), {
    method: "GET",
    headers: {
      "Content-Type": "application/json",
    },
  });

  return parseJsonResponse<PublishedEventDetails>(response);
};

export const createCheckoutSession = async (
  accessToken: string,
  eventId: string,
  ticketTypeId: string,
): Promise<CreateCheckoutSessionResponse> => {
  const response = await fetch(apiUrl("/api/v1/payments/checkout-session"), {
    method: "POST",
    headers: {
      Authorization: `Bearer ${accessToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ eventId, ticketTypeId }),
  });

  return parseJsonResponse<CreateCheckoutSessionResponse>(response);
};

export const confirmCheckoutSession = async (
  accessToken: string,
  sessionId: string,
): Promise<ConfirmCheckoutSessionResponse> => {
  const response = await fetch(apiUrl("/api/v1/payments/confirm-session"), {
    method: "POST",
    headers: {
      Authorization: `Bearer ${accessToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify({ sessionId }),
  });

  return parseJsonResponse<ConfirmCheckoutSessionResponse>(response);
};

export const purchaseTicket = async (
  accessToken: string,
  eventId: string,
  ticketTypeId: string,
): Promise<void> => {
  const response = await fetch(
    apiUrl(`/api/v1/events/${eventId}/ticket-types/${ticketTypeId}/tickets`),
    {
      method: "POST",
      headers: {
        Authorization: `Bearer ${accessToken}`,
        "Content-Type": "application/json",
      },
    },
  );

  await ensureOkResponse(response);
};

export const listTickets = async (
  accessToken: string,
  page: number,
): Promise<SpringBootPagination<TicketSummary>> => {
  const response = await fetch(apiUrl(`/api/v1/tickets?page=${page}&size=8`), {
    method: "GET",
    headers: {
      Authorization: `Bearer ${accessToken}`,
      "Content-Type": "application/json",
    },
  });

  return parseJsonResponse<SpringBootPagination<TicketSummary>>(response);
};

export const getTicket = async (
  accessToken: string,
  id: string,
): Promise<TicketDetails> => {
  const response = await fetch(apiUrl(`/api/v1/tickets/${id}`), {
    method: "GET",
    headers: {
      Authorization: `Bearer ${accessToken}`,
      "Content-Type": "application/json",
    },
  });

  return parseJsonResponse<TicketDetails>(response);
};

export const getTicketQr = async (
  accessToken: string,
  id: string,
): Promise<Blob> => {
  const response = await fetch(apiUrl(`/api/v1/tickets/${id}/qr-codes`), {
    method: "GET",
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  });

  if (response.ok) {
    return await response.blob();
  }
  throw new Error("Unable to get ticket QR code");
};

export const validateTicket = async (
  accessToken: string,
  request: TicketValidationRequest,
): Promise<TicketValidationResponse> => {
  const response = await fetch(apiUrl(`/api/v1/ticket-validations`), {
    method: "POST",
    headers: {
      Authorization: `Bearer ${accessToken}`,
      "Content-Type": "application/json",
    },
    body: JSON.stringify(request),
  });

  return parseJsonResponse<TicketValidationResponse>(response);
};
