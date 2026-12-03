package com.chuange.diy.backend.service;

import com.chuange.diy.backend.model.db.AddressType;
import com.chuange.diy.backend.model.db.ShopUser;
import com.chuange.diy.backend.model.db.UserAddress;
import com.chuange.diy.backend.model.db.embeddable.Address;
import com.chuange.diy.backend.model.exception.ServiceExceptionResponse;
import com.chuange.diy.backend.repository.ShopUserRepository;
import com.chuange.diy.backend.repository.UserAddressRepository;
import com.chuange.diy.backend.service.validator.AddressValidator;
import com.chuange.diy.backend.service.validator.PhoneValidator;
import com.chuange.diy.backend.service.validator.UserValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.chuange.diy.backend.model.exception.AppError.ERROR1002;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1006;
import static com.chuange.diy.backend.model.exception.AppError.ERROR1009;
import static com.chuange.diy.backend.model.exception.AppError.ERROR101;
import static com.chuange.diy.backend.model.exception.AppError.ERROR310;

@Service
public class UserAddressService {

    private static final Logger logger = LoggerFactory.getLogger(UserAddressService.class);

    private final UserAddressRepository userAddressRepository;
    private final ShopUserRepository shopUserRepository;

    public UserAddressService(UserAddressRepository userAddressRepository,
                              ShopUserRepository shopUserRepository) {
        this.userAddressRepository = userAddressRepository;
        this.shopUserRepository = shopUserRepository;
    }

    @Transactional(readOnly = true)
    public List<UserAddress> listByUser(Long userId, AddressType type) {
        if (type == null) {
            return userAddressRepository.findByUser_IdOrderByIsDefaultDescIdAsc(userId);
        }
        return userAddressRepository.findByUser_IdAndTypeOrderByIsDefaultDescIdAsc(userId, type);
    }

    @Transactional
    public UserAddress create(Long userId,
                              AddressType type,
                              String recipientName,
                              String phoneCountryCode,
                              String phone,
                              Address address,
                              boolean setAsDefault) {
        ShopUser user = shopUserRepository.findById(userId)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR310, 401));
        validateFields(type, recipientName, phoneCountryCode, phone, address);

        boolean shouldBeDefault = setAsDefault
                || !userAddressRepository.existsByUser_IdAndTypeAndIsDefaultTrue(userId, type);
        if (shouldBeDefault) {
            int cleared = userAddressRepository.clearDefaultByUserIdAndType(userId, type);
            if (cleared > 0) {
                logger.info("Cleared {} previous default {} address(es) for userId={}", cleared, type, userId);
            }
        }

        UserAddress entity = new UserAddress();
        entity.user = user;
        entity.type = type;
        applyFields(entity, recipientName, phoneCountryCode, phone, address);
        entity.isDefault = shouldBeDefault;

        UserAddress saved = userAddressRepository.save(entity);
        logger.info("Created {} address id={} (default={}) for userId={}", type, saved.id, saved.isDefault, userId);
        return saved;
    }

    @Transactional
    public UserAddress update(Long userId,
                              Long addressId,
                              AddressType type,
                              String recipientName,
                              String phoneCountryCode,
                              String phone,
                              Address address,
                              Boolean setAsDefault) {
        UserAddress existing = userAddressRepository.findByIdAndUser_Id(addressId, userId)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1002, 404, "Address not found"));

        AddressType targetType = type != null ? type : existing.type;
        validateFields(targetType, recipientName, phoneCountryCode, phone, address);

        boolean willBeDefault = Boolean.TRUE.equals(setAsDefault)
                || (setAsDefault == null && existing.isDefault);
        if (willBeDefault) {
            userAddressRepository.clearDefaultByUserIdAndType(userId, targetType);
            existing = userAddressRepository.findByIdAndUser_Id(addressId, userId)
                    .orElseThrow(() -> new ServiceExceptionResponse(ERROR1002, 404, "Address not found"));
        }

        existing.type = targetType;
        applyFields(existing, recipientName, phoneCountryCode, phone, address);
        if (setAsDefault != null) {
            existing.isDefault = setAsDefault;
        }

        UserAddress saved = userAddressRepository.save(existing);
        logger.info("Updated {} address id={} (default={}) for userId={}", saved.type, saved.id, saved.isDefault, userId);
        return saved;
    }

    @Transactional
    public UserAddress setDefault(Long userId, Long addressId) {
        UserAddress existing = userAddressRepository.findByIdAndUser_Id(addressId, userId)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1002, 404, "Address not found"));
        AddressType type = existing.type;

        userAddressRepository.clearDefaultByUserIdAndType(userId, type);
        UserAddress reloaded = userAddressRepository.findByIdAndUser_Id(addressId, userId)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1002, 404, "Address not found"));
        reloaded.isDefault = true;

        UserAddress saved = userAddressRepository.save(reloaded);
        logger.info("Set default {} address id={} for userId={}", type, saved.id, userId);
        return saved;
    }

    @Transactional
    public void delete(Long userId, Long addressId) {
        UserAddress existing = userAddressRepository.findByIdAndUser_Id(addressId, userId)
                .orElseThrow(() -> new ServiceExceptionResponse(ERROR1002, 404, "Address not found"));
        AddressType type = existing.type;
        boolean wasDefault = existing.isDefault;
        userAddressRepository.delete(existing);

        if (wasDefault) {
            List<UserAddress> remaining = userAddressRepository.findByUser_IdAndTypeOrderByIsDefaultDescIdAsc(userId, type);
            if (!remaining.isEmpty()) {
                UserAddress nextDefault = remaining.get(0);
                nextDefault.isDefault = true;
                userAddressRepository.save(nextDefault);
                logger.info("Promoted {} address id={} to default for userId={}", type, nextDefault.id, userId);
            }
        }
        logger.info("Deleted {} address id={} for userId={}", type, addressId, userId);
    }

    private void validateFields(AddressType type,
                                String recipientName,
                                String phoneCountryCode,
                                String phone,
                                Address address) {
        if (type == null) {
            throw new ServiceExceptionResponse(ERROR101, 400, "Address type is required");
        }
        if (!UserValidator.isValidName(recipientName, true)) {
            throw new ServiceExceptionResponse(ERROR1009, 400, "Recipient name must be at most 80 characters");
        }
        if (!PhoneValidator.isValidPhone(phoneCountryCode, phone, true)) {
            throw new ServiceExceptionResponse(ERROR1006, 400);
        }
        AddressValidator.validate(address, false);
    }

    private void applyFields(UserAddress entity,
                             String recipientName,
                             String phoneCountryCode,
                             String phone,
                             Address address) {
        entity.recipientName = (recipientName == null || recipientName.isBlank()) ? null : recipientName.trim();
        String cleanPhone = (phone == null || phone.isBlank()) ? null : phone.trim();
        entity.phone = cleanPhone;
        entity.phoneCountryCode = cleanPhone == null
                ? null
                : ((phoneCountryCode == null || phoneCountryCode.isBlank()) ? "+86" : phoneCountryCode.trim());
        if (entity.address == null) {
            entity.address = new Address();
        }
        AddressMapper.map(entity.address, address);
    }
}
