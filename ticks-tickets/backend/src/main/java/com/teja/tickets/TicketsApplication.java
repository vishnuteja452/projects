package com.teja.tickets;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class TicketsApplication {

  static {
    if ("Asia/Calcutta".equals(TimeZone.getDefault().getID())) {
      System.setProperty("user.timezone", "Asia/Kolkata");
      TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
    }
  }

  public static void main(String[] args) {
    SpringApplication.run(TicketsApplication.class, args);
  }

}
