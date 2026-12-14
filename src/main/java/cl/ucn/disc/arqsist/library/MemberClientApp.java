/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */

package cl.ucn.disc.arqsist.library;

import cl.ucn.disc.arqsist.library.grpc.MemberClient;
import cl.ucn.disc.arqsist.library.grpc.MemberGrpcService;
import cl.ucn.disc.arqsist.library.model.Member;
import cl.ucn.disc.arqsist.library.service.NotFoundException;
import io.grpc.StatusRuntimeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The main class of the member gRPC client.
 */
public final class MemberClientApp {

  /**
   * The logger.
   */
  private static final Logger log = LoggerFactory.getLogger(MemberClientApp.class);

  /**
   * List all members and the members given as arguments.
   * Exit with code 1 when a call fails.
   *
   * @param args the member IDs to read
   */
  public static void main(String[] args) {
    String grpcTargetHost = env("GRPC_TARGET_HOST", MemberGrpcService.HOST);
    log.info("Configuration: GRPC_TARGET_HOST={}", grpcTargetHost);

    // try-with-resources closes the channel before a catch block runs.
    try (MemberClient client = new MemberClient(grpcTargetHost, MemberGrpcService.PORT)) {
      // List every member that the server has.
      for (Member member : client.findAll()) {
        log.info("member {}: {} <{}>", member.getId(), member.getName(), member.getEmail());
      }
      // Then read the members whose IDs arrive as arguments.
      for (String arg : args) {
        Member member = client.findById(Integer.parseInt(arg));
        log.info("member {}: {} <{}>", member.getId(), member.getName(), member.getEmail());
      }
    } catch (NotFoundException e) {
      log.error("member not found: {}", e.getMessage());
      System.exit(1);
    } catch (IllegalArgumentException e) {
      // A non-numeric argument (NumberFormatException) or INVALID_ARGUMENT from the server.
      log.error("invalid argument: {}", e.getMessage());
      System.exit(1);
    } catch (StatusRuntimeException e) {
      // For example UNAVAILABLE when the server is not running.
      log.error("the gRPC call failed: {}", e.getStatus());
      System.exit(1);
    }
  }

  /**
   * Read an environment variable or return the default when unset or blank.
   *
   * @param name         the variable name
   * @param defaultValue the fallback value
   * @return the effective value
   */
  private static String env(String name, String defaultValue) {
    String value = System.getenv(name);
    return (value == null || value.isBlank()) ? defaultValue : value;
  }
}