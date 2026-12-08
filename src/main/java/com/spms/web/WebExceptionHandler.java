package com.spms.web;

import com.spms.exception.NotFoundException;
import com.spms.exception.SpmsException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Error handling for the browser pages. It applies only to controllers in this package and is
 * ordered before the JSON handler, so a page never receives an RFC 9457 JSON body and the API
 * never receives HTML. Messages come from our own exceptions, never from stack traces
 * (OWASP A10: mishandling of exceptional conditions).
 */
@ControllerAdvice(basePackages = "com.spms.web")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class WebExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    String notFound(NotFoundException e, Model model) {
        model.addAttribute("status", 404);
        model.addAttribute("message", e.getMessage());
        return "error";
    }

    @ExceptionHandler(SpmsException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    String rejected(SpmsException e, Model model) {
        model.addAttribute("status", 400);
        model.addAttribute("message", e.getMessage());
        return "error";
    }
}
