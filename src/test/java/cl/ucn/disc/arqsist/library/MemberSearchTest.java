/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */

package cl.ucn.disc.arqsist.library;

import cl.ucn.disc.arqsist.library.dao.MemberDao;
import cl.ucn.disc.arqsist.library.db.Database;
import cl.ucn.disc.arqsist.library.grpc.MemberClient;
import cl.ucn.disc.arqsist.library.grpc.MemberGrpcService;
import cl.ucn.disc.arqsist.library.model.Member;
import cl.ucn.disc.arqsist.library.service.MemberService;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests the SearchMembers gRPC round trip and acceptance cases.
 */
final class MemberSearchTest {

  @Test
  void searchMembersAcceptanceCases() throws Exception {
    Database db = new Database("jdbc:sqlite::memory:");
    MemberService memberService = new MemberService(new MemberDao(db.connectionSource()));

    String serverName = InProcessServerBuilder.generateName();
    Server server = InProcessServerBuilder.forName(serverName).directExecutor()
        .addService(new MemberGrpcService(memberService))
        .build()
        .start();
    ManagedChannel channel =
        InProcessChannelBuilder.forName(serverName).directExecutor().build();

    try (MemberClient client = new MemberClient(channel)) {
      client.register(new Member("Ada Lovelace", "ada@example.com"));
      client.register(new Member("Grace Hopper", "grace@example.com"));
      client.register(new Member("Alan Turing", "alan@example.com"));

      // Case 1: lowercase substring match
      List<Member> case1 = client.search("ada");
      assertEquals(List.of("Ada Lovelace"), case1.stream().map(Member::getName).toList());

      // Case 2: ASCII case-insensitive match
      List<Member> case2 = client.search("ADA");
      assertEquals(List.of("Ada Lovelace"), case2.stream().map(Member::getName).toList());

      // Case 3: leading and trailing whitespace trimmed
      List<Member> case3 = client.search("  ada  ");
      assertEquals(List.of("Ada Lovelace"), case3.stream().map(Member::getName).toList());

      // Case 4: multiple matches ordered by ID ascending
      List<Member> case4 = client.search("a");
      assertEquals(
          List.of("Ada Lovelace", "Grace Hopper", "Alan Turing"),
          case4.stream().map(Member::getName).toList());

      // Case 5: no match returns empty list with OK
      List<Member> case5 = client.search("zzz");
      assertTrue(case5.isEmpty());

      // Case 6: SQL wildcards % and _ are treated as literal characters
      assertTrue(client.search("%").isEmpty());
      assertTrue(client.search("_").isEmpty());

      // Case 7: blank queries fail with INVALID_ARGUMENT mapped to IllegalArgumentException
      assertThrows(IllegalArgumentException.class, () -> client.search(""));
      assertThrows(IllegalArgumentException.class, () -> client.search("   "));
    } finally {
      server.shutdownNow();
    }
  }
}