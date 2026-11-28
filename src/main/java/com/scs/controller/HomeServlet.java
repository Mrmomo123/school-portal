package com.scs.controller;

import com.scs.model.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

/** Context root "/" -> sends the user to their role's dashboard. */
@WebServlet("")
public class HomeServlet extends BaseServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        User u = currentUser(req);
        redirect(req, res, u == null ? "/login" : u.getRole().home());
    }
}
