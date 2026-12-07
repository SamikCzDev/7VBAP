package cz.sportres.service.impl;

import cz.sportres.domain.Equipment;
import cz.sportres.dto.EquipmentRequest;
import cz.sportres.dto.EquipmentResponse;
import cz.sportres.exception.ConflictException;
import cz.sportres.exception.ResourceNotFoundException;
import cz.sportres.mapper.EquipmentMapper;
import cz.sportres.repository.EquipmentRepository;
import cz.sportres.repository.ReservationRepository;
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
    private final EquipmentMapper equipmentMapper;

    public EquipmentServiceImpl(EquipmentRepository equipmentRepository,
                                ReservationRepository reservationRepository,
                                EquipmentMapper equipmentMapper) {
        this.equipmentRepository = equipmentRepository;
        this.reservationRepository = reservationRepository;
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
        if (reservationRepository.existsByItemsEquipmentId(id)) {
            throw new ConflictException(
                    "Vybavení '" + equipment.getName() + "' nelze smazat, je součástí rezervací");
        }
        equipmentRepository.delete(equipment);
    }

    private Equipment getEquipment(Long id) {
        return equipmentRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Vybavení", id));
    }

    private static ConflictException duplicateName(String name) {
        return new ConflictException("Vybavení s názvem '" + name + "' již existuje");
    }
}
