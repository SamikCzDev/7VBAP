package cz.sportres.service.impl;

import cz.sportres.domain.Equipment;
import cz.sportres.dto.EquipmentRequest;
import cz.sportres.dto.EquipmentResponse;
import cz.sportres.exception.ConflictException;
import cz.sportres.exception.ResourceNotFoundException;
import cz.sportres.mapper.EquipmentMapper;
import cz.sportres.repository.EquipmentRepository;
import cz.sportres.repository.ReservationRepository;
import cz.sportres.repository.VenueRepository;
import cz.sportres.service.EquipmentService;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EquipmentServiceImpl implements EquipmentService {

    private final EquipmentRepository equipmentRepository;
    private final ReservationRepository reservationRepository;
    private final VenueRepository venueRepository;
    private final EquipmentMapper equipmentMapper;

    public EquipmentServiceImpl(EquipmentRepository equipmentRepository,
                                ReservationRepository reservationRepository,
                                VenueRepository venueRepository,
                                EquipmentMapper equipmentMapper) {
        this.equipmentRepository = equipmentRepository;
        this.reservationRepository = reservationRepository;
        this.venueRepository = venueRepository;
        this.equipmentMapper = equipmentMapper;
    }

    @Override
    public List<EquipmentResponse> findAll() {
        return equipmentRepository.findAll(Sort.by("name")).stream().map(equipmentMapper::toResponse).toList();
    }

    @Override
    public EquipmentResponse findById(Long id) {
        return equipmentMapper.toResponse(getEquipment(id));
    }

    @Override
    @Transactional
    public EquipmentResponse create(EquipmentRequest request) {
        String name = request.name().trim();
        if (equipmentRepository.existsByNameIgnoreCase(name)) {
            throw duplicateName(name);
        }
        Equipment equipment = new Equipment(name, request.rentalPrice(), request.totalQuantity());
        return equipmentMapper.toResponse(equipmentRepository.save(equipment));
    }

    @Override
    @Transactional
    public EquipmentResponse update(Long id, EquipmentRequest request) {
        Equipment equipment = getEquipment(id);
        String name = request.name().trim();
        if (equipmentRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw duplicateName(name);
        }
        equipment.setName(name);
        equipment.setRentalPrice(request.rentalPrice());
        equipment.setTotalQuantity(request.totalQuantity());
        return equipmentMapper.toResponse(equipment);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Equipment equipment = getEquipment(id);
        if (venueRepository.existsByEquipmentId(id)) {
            throw new ConflictException(
                    "Equipment '" + equipment.getName() + "' cannot be deleted, it is offered by a venue");
        }
        if (reservationRepository.existsByItemsEquipmentId(id)) {
            throw new ConflictException(
                    "Equipment '" + equipment.getName() + "' cannot be deleted, it is used in reservations");
        }
        equipmentRepository.delete(equipment);
    }

    private Equipment getEquipment(Long id) {
        return equipmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Equipment", id));
    }

    private static ConflictException duplicateName(String name) {
        return new ConflictException("Equipment named '" + name + "' already exists");
    }
}
