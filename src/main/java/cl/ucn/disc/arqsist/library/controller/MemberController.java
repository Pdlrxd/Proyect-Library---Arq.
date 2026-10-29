/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.controller;

import cl.ucn.disc.arqsist.library.model.Member;
import cl.ucn.disc.arqsist.library.service.MemberService;
import io.javalin.config.JavalinConfig;

/**
 * Controller for member operations.
 */
public final class MemberController {

    private final MemberService service;

    /**
     * Constructs a new MemberController.
     *
     * @param service the member service
     */
    public MemberController(MemberService service) {
        this.service = service;
    }

    /**
     * Registers the member routes in Javalin.
     *
     * @param config the Javalin configuration
     */
    public void register(JavalinConfig config) {
        config.routes.get("/members", ctx -> ctx.json(service.findAll()));
        config.routes.post("/members", ctx -> ctx.json(service.register(ctx.bodyAsClass(Member.class))));
    }
}