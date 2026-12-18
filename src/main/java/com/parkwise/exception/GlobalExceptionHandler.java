package com.parkwise.exception;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@ControllerAdvice
public class GlobalExceptionHandler {

  @ExceptionHandler({
      ParkingException.class,
      DataIntegrityViolationException.class,
      MethodArgumentTypeMismatchException.class,
      IllegalArgumentException.class
  })
  public String handle(Exception e, HttpServletRequest req, RedirectAttributes ra) {
    String msg = e instanceof ParkingException
        ? e.getMessage()
        : e instanceof DataIntegrityViolationException
            ? "That record or code already exists in the system."
            : "Invalid request parameters provided.";
    ra.addFlashAttribute("error", msg);
    return "redirect:" + resolveRedirectTarget(req);
  }

  @ExceptionHandler(AccessDeniedException.class)
  public String handleAccessDenied(RedirectAttributes ra) {
    ra.addFlashAttribute("error", "Your session is unavailable or your account is disabled.");
    return "redirect:/login";
  }

  private String resolveRedirectTarget(HttpServletRequest req) {
    String referer = req.getHeader("Referer");
    if (referer != null && !referer.isBlank()) {
      try {
        URI uri = URI.create(referer);
        String refPath = uri.getPath();
        if (refPath != null && refPath.startsWith("/") && !refPath.startsWith("//")) {
          return refPath;
        }
      } catch (IllegalArgumentException ignored) {
      }
    }
    String path = req.getRequestURI();
    if (path.startsWith("/register")) return "/register";
    if (path.startsWith("/admin/slots") || path.startsWith("/admin/slot")) return "/admin/slots";
    if (path.startsWith("/admin/bookings") || path.startsWith("/admin/booking") || path.startsWith("/admin/entry")) return "/admin/bookings";
    if (path.startsWith("/admin/payments")) return "/admin/payments";
    if (path.startsWith("/admin/customers") || path.startsWith("/admin/user")) return "/admin/customers";
    if (path.startsWith("/admin/profile")) return "/admin/profile";
    if (path.startsWith("/admin")) return "/admin";
    if (path.startsWith("/vehicles")) return "/vehicles";
    if (path.startsWith("/history")) return "/history";
    if (path.startsWith("/payments")) return "/payments";
    if (path.startsWith("/profile")) return "/profile";
    return "/dashboard";
  }
}
