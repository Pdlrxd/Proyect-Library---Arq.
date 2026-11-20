/*
 * Copyright (c) 2026. Arquitectura de Sistemas, DISC, UCN, Antofagasta.
 */
package cl.ucn.disc.arqsist.library.service;

import cl.ucn.disc.arqsist.library.dao.MemberDao;
import cl.ucn.disc.arqsist.library.model.Member;

import java.util.List;

/**
 * Service class for managing library members and their interactions.
 */
public final class MemberService {

    private final MemberDao memberDao;

    /**
     * Constructs a new MemberService.
     *
     * @param memberDao the member data access object
     */
    public MemberService(MemberDao memberDao) {
        this.memberDao = memberDao;
    }

    /**
     * Registers a new member in the library.
     *
     * @param member the member to register
     * @return the registered member
     */
    public Member register(Member member) {
        memberDao.create(member);
        return member;
    }

    /**
     * Finds all registered members.
     *
     * @return a list of all members
     */
    public List<Member> findAll() {
        return memberDao.findAll();
    }

    /**
   * Find a member by ID.
   *
   * @param id the member ID
   * @return the member
   * @throws NotFoundException if the member does not exist
   */
  public Member findById(int id) {
    
    Member member = memberDao.findById(id);
    if (member == null) {
      throw new NotFoundException("Member not found: " + id);
    }
    return member;
  }
}