package com.teja.tickets.exceptions;

public class PaymentProcessingException extends EventTicketException {

  public PaymentProcessingException() {
  }

  public PaymentProcessingException(String message) {
    super(message);
  }

  public PaymentProcessingException(String message, Throwable cause) {
    super(message, cause);
  }
}
