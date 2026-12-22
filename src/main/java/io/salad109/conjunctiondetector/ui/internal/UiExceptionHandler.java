package io.salad109.conjunctiondetector.ui.internal;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@ControllerAdvice
class UiExceptionHandler {

    @ExceptionHandler(ResponseStatusException.class)
    public String handleNotFound(ResponseStatusException ex, Model model, HttpServletResponse response) {
        response.setStatus(ex.getStatusCode().value());
        model.addAttribute("status", ex.getStatusCode().value());
        model.addAttribute("reason", ex.getReason());
        return "error";
    }

    // An ID that isn't a number, or is too long for one
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String handleBadId(Model model, HttpServletResponse response) {
        return handleNotFound(new ResponseStatusException(HttpStatus.NOT_FOUND), model, response);
    }
}
