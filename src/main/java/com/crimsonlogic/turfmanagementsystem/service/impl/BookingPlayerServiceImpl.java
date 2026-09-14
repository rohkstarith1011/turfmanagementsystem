package com.crimsonlogic.turfmanagementsystem.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import com.crimsonlogic.turfmanagementsystem.security.CustomUserDetails;

import com.crimsonlogic.turfmanagementsystem.dto.requestdtos.BookingPlayerRequestDTO;
import com.crimsonlogic.turfmanagementsystem.dto.responsedtos.BookingPlayerResponseDTO;
import com.crimsonlogic.turfmanagementsystem.entity.Booking;
import com.crimsonlogic.turfmanagementsystem.entity.BookingPlayer;
import com.crimsonlogic.turfmanagementsystem.entity.Player;
import com.crimsonlogic.turfmanagementsystem.entity.Role;
import com.crimsonlogic.turfmanagementsystem.entity.enums.BookingStatus;
import com.crimsonlogic.turfmanagementsystem.entity.enums.UserStatus;
import com.crimsonlogic.turfmanagementsystem.repository.BookingPlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.BookingRepository;
import com.crimsonlogic.turfmanagementsystem.repository.PlayerRepository;
import com.crimsonlogic.turfmanagementsystem.repository.RoleRepository;
import com.crimsonlogic.turfmanagementsystem.repository.UserRoleRepository;
import com.crimsonlogic.turfmanagementsystem.service.interfaces.IBookingPlayerService;

@Service
public class BookingPlayerServiceImpl
        implements IBookingPlayerService {

    private final BookingPlayerRepository bookingPlayerRepository;
    private final BookingRepository bookingRepository;
    private final PlayerRepository playerRepository;
    private final UserRoleRepository userRoleRepository;
    private final RoleRepository roleRepository;

    public BookingPlayerServiceImpl(
            BookingPlayerRepository bookingPlayerRepository,
            BookingRepository bookingRepository,
            PlayerRepository playerRepository,
            UserRoleRepository userRoleRepository,
            RoleRepository roleRepository) {

        this.bookingPlayerRepository = bookingPlayerRepository;
        this.bookingRepository = bookingRepository;
        this.playerRepository = playerRepository;
        this.userRoleRepository = userRoleRepository;
        this.roleRepository = roleRepository;
    }

    // =========================
    // CREATE BOOKING PLAYER
    // =========================

    @Override
    @Transactional
    public BookingPlayerResponseDTO createBookingPlayer(
            BookingPlayerRequestDTO requestDTO) {

        Booking booking = bookingRepository
                .findByBookingIdForUpdate(requestDTO.getBookingId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found"));

        verifyBookingOwnerOrAdmin(booking);

        if (booking.getStatus() == BookingStatus.CANCELLED ||
            booking.getStatus() == BookingStatus.COMPLETED ||
            booking.getStatus() == BookingStatus.NO_SHOW) {
            throw new IllegalArgumentException(
                    "Cannot add player to a booking in terminal state: " + booking.getStatus());
        }

        Player player = playerRepository
                .findById(requestDTO.getPlayerId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Player not found"));

        if (player.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Player must be ACTIVE");
        }

        if (!hasActivePlayerRole(
                player.getUser().getUserId())) {

            throw new IllegalArgumentException(
                    "Player does not have an ACTIVE PLAYER role");
        }

        boolean alreadyAdded =
                bookingPlayerRepository
                        .existsByBookingBookingIdAndPlayerPlayerId(
                                booking.getBookingId(),
                                player.getPlayerId());

        if (alreadyAdded) {
            throw new IllegalArgumentException(
                    "Player is already added to this booking");
        }

        long activePlayers =
                bookingPlayerRepository
                        .findByBookingBookingId(
                                booking.getBookingId())
                        .stream()
                        .filter(bp ->
                                "ACTIVE".equalsIgnoreCase(
                                        bp.getStatus()))
                        .count();

        if (activePlayers >= booking.getNumberOfPlayers()) {
            throw new IllegalArgumentException(
                    "Booking player limit is full");
        }

        BookingPlayer bookingPlayer =
                new BookingPlayer();

        bookingPlayer.setBooking(booking);
        bookingPlayer.setPlayer(player);

        // Always derive the name from Player
        bookingPlayer.setPlayerName(player.getName());

        bookingPlayer.setStatus("ACTIVE");

        BookingPlayer saved =
                bookingPlayerRepository.save(bookingPlayer);

        return mapToResponseDTO(saved);
    }

    // =========================
    // GET BY ID
    // =========================

    @Override
    @Transactional(readOnly = true)
    public BookingPlayerResponseDTO getBookingPlayerById(
            String bookingPlayerId) {

        BookingPlayer bookingPlayer =
                bookingPlayerRepository
                        .findById(bookingPlayerId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Booking player not found"));

        verifyBookingPlayerReadAccess(bookingPlayer.getBooking());

        return mapToResponseDTO(bookingPlayer);
    }

    // =========================
    // GET ALL
    // =========================

    @Override
    @Transactional(readOnly = true)
    public List<BookingPlayerResponseDTO> getAllBookingPlayers() {

        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (!isAdmin) {
            throw new AccessDeniedException("Only administrators can access all booking players globally.");
        }

        return bookingPlayerRepository.findAll()
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    // =========================
    // GET BY BOOKING
    // =========================

    @Override
    @Transactional(readOnly = true)
    public List<BookingPlayerResponseDTO>
    getBookingPlayersByBooking(String bookingId) {

        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));

        verifyBookingPlayerReadAccess(booking);

        return bookingPlayerRepository
                .findByBookingBookingId(bookingId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    // =========================
    // GET BY PLAYER
    // =========================

    @Override
    @Transactional(readOnly = true)
    public List<BookingPlayerResponseDTO>
    getBookingPlayersByPlayer(String playerId) {

        verifyPlayerAccess(playerId);

        return bookingPlayerRepository
                .findByPlayerPlayerId(playerId)
                .stream()
                .map(this::mapToResponseDTO)
                .toList();
    }

    // =========================
    // UPDATE
    // =========================

    @Override
    @Transactional
    public BookingPlayerResponseDTO updateBookingPlayer(
            String bookingPlayerId,
            BookingPlayerRequestDTO requestDTO) {

        BookingPlayer bookingPlayer =
                bookingPlayerRepository
                        .findById(bookingPlayerId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Booking player not found"));

        verifyBookingOwnerOrAdmin(bookingPlayer.getBooking());

        // Booking cannot be changed
        if (!bookingPlayer.getBooking()
                .getBookingId()
                .equals(requestDTO.getBookingId())) {

            throw new IllegalArgumentException(
                    "Booking cannot be changed");
        }

        // Player cannot be changed
        if (!bookingPlayer.getPlayer()
                .getPlayerId()
                .equals(requestDTO.getPlayerId())) {

            throw new IllegalArgumentException(
                    "Player cannot be changed");
        }

        Booking booking = bookingRepository
                .findByBookingIdForUpdate(bookingPlayer.getBooking().getBookingId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found"));

        if (booking.getStatus() == BookingStatus.CANCELLED ||
            booking.getStatus() == BookingStatus.COMPLETED ||
            booking.getStatus() == BookingStatus.NO_SHOW) {
            throw new IllegalArgumentException(
                    "Cannot update player for a booking in terminal state: " + booking.getStatus());
        }

        Player player =
                bookingPlayer.getPlayer();

        if (player.getStatus() != UserStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Player must be ACTIVE");
        }

        if (!hasActivePlayerRole(
                player.getUser().getUserId())) {

            throw new IllegalArgumentException(
                    "Player does not have an ACTIVE PLAYER role");
        }

        // Reactivate inactive BookingPlayer
        if ("INACTIVE".equalsIgnoreCase(
                bookingPlayer.getStatus())) {

            long activePlayers =
                    bookingPlayerRepository
                            .findByBookingBookingId(
                                    booking.getBookingId())
                            .stream()
                            .filter(bp ->
                                    "ACTIVE".equalsIgnoreCase(
                                            bp.getStatus()))
                            .count();

            if (activePlayers >= booking.getNumberOfPlayers()) {
                throw new IllegalArgumentException(
                        "Booking player limit is full");
            }

            bookingPlayer.setStatus("ACTIVE");
        }

        // Keep name synchronized with Player
        bookingPlayer.setPlayerName(player.getName());

        BookingPlayer updated =
                bookingPlayerRepository.save(bookingPlayer);

        return mapToResponseDTO(updated);
    }

    // =========================
    // DEACTIVATE
    // =========================

    @Override
    @Transactional
    public void deactivateBookingPlayer(
            String bookingPlayerId) {

        BookingPlayer bookingPlayer =
                bookingPlayerRepository
                        .findById(bookingPlayerId)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Booking player not found"));

        verifyBookingOwnerOrAdmin(bookingPlayer.getBooking());

        Booking booking = bookingRepository
                .findByBookingIdForUpdate(bookingPlayer.getBooking().getBookingId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Booking not found"));

        if (booking.getStatus() == BookingStatus.CANCELLED ||
            booking.getStatus() == BookingStatus.COMPLETED ||
            booking.getStatus() == BookingStatus.NO_SHOW) {
            throw new IllegalArgumentException(
                    "Cannot deactivate player for a booking in terminal state: " + booking.getStatus());
        }

        if ("INACTIVE".equalsIgnoreCase(
                bookingPlayer.getStatus())) {

            throw new IllegalArgumentException(
                    "Booking player is already INACTIVE");
        }

        bookingPlayer.setStatus("INACTIVE");

        bookingPlayerRepository.save(bookingPlayer);
    }

    // =========================
    // PLAYER ROLE CHECK
    // =========================

    private boolean hasActivePlayerRole(String userId) {

        Role playerRole =
                roleRepository
                        .findByRoleName("PLAYER")
                        .orElse(null);

        if (playerRole == null) {
            return false;
        }

        return userRoleRepository
                .findByUserUserId(userId)
                .stream()
                .anyMatch(userRole ->
                        userRole.getRole()
                                .getRoleId()
                                .equals(playerRole.getRoleId())
                        &&
                        userRole.getStatus() == UserStatus.ACTIVE);
    }

    // =========================
    // ENTITY → RESPONSE DTO
    // =========================

    private BookingPlayerResponseDTO mapToResponseDTO(
            BookingPlayer bookingPlayer) {

        BookingPlayerResponseDTO response =
                new BookingPlayerResponseDTO();

        response.setBookingPlayerId(
                bookingPlayer.getBookingPlayerId());

        response.setBookingId(
                bookingPlayer.getBooking()
                        .getBookingId());

        response.setPlayerId(
                bookingPlayer.getPlayer()
                        .getPlayerId());

        response.setPlayerName(
                bookingPlayer.getPlayerName());

        response.setStatus(
                bookingPlayer.getStatus());

        return response;
    }

    private CustomUserDetails getAuthenticatedUserDetails() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof CustomUserDetails)) {
            throw new AccessDeniedException("Unable to verify user identity.");
        }
        return (CustomUserDetails) auth.getPrincipal();
    }

    private void verifyBookingOwnerOrAdmin(Booking booking) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return;
        }

        String currentUserId = userDetails.getUser().getUserId();
        if (!booking.getPlayer().getUser().getUserId().equals(currentUserId)) {
            throw new AccessDeniedException("Only the primary booking owner can manage booking players.");
        }
    }

    private void verifyBookingPlayerReadAccess(Booking booking) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) return;

        String currentUserId = userDetails.getUser().getUserId();

        boolean isPlayer = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_PLAYER"));
        if (isPlayer) {
            if (booking.getPlayer().getUser().getUserId().equals(currentUserId)) {
                return;
            }
        }

        boolean isOwner = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_OWNER"));
        if (isOwner) {
            if (booking.getSlot().getPlayingArea().getFacility().getOwner() != null &&
                booking.getSlot().getPlayingArea().getFacility().getOwner().getUser().getUserId().equals(currentUserId)) {
                return;
            }
        }

        boolean isManager = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));
        if (isManager) {
            if (booking.getSlot().getPlayingArea().getFacility().getManager() != null &&
                booking.getSlot().getPlayingArea().getFacility().getManager().getUser().getUserId().equals(currentUserId)) {
                return;
            }
        }

        throw new AccessDeniedException("You do not have permission to view players for this booking.");
    }

    private void verifyPlayerAccess(String playerId) {
        CustomUserDetails userDetails = getAuthenticatedUserDetails();
        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) return;

        Player player = playerRepository.findById(playerId)
            .orElseThrow(() -> new IllegalArgumentException("Player not found"));
            
        if (!player.getUser().getUserId().equals(userDetails.getUser().getUserId())) {
            throw new AccessDeniedException("You do not have permission to view this player's data.");
        }
    }
}