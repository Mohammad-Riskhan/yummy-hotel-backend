package com.riskhan.yummy_pos._bk.service.impl;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.riskhan.yummy_pos._bk.dto.request.SettingsRequest;
import com.riskhan.yummy_pos._bk.dto.response.SettingsResponse;
import com.riskhan.yummy_pos._bk.enums.SettingKey;
import com.riskhan.yummy_pos._bk.exception.InvalidInputException;
import com.riskhan.yummy_pos._bk.repository.SettingRepository;
import com.riskhan.yummy_pos._bk.service.ImageService;
import com.riskhan.yummy_pos._bk.service.SettingService;
import com.riskhan.yummy_pos._bk.util.TextUtil;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SettingServiceImpl implements SettingService {

	private static final Set<Integer> PAPER_WIDTHS = Set.of(58, 80);

	private final SettingRepository settingRepository;
	private final ImageService imageService;

	@Override
	@Transactional(readOnly = true)
	public SettingsResponse find() {
		Map<SettingKey, String> values = new EnumMap<>(SettingKey.class);
		settingRepository.findAll().forEach(setting -> values.put(setting.getKey(), setting.getValue()));
		return new SettingsResponse(values.get(SettingKey.RESTAURANT_NAME), values.get(SettingKey.ADDRESS),
				values.get(SettingKey.PHONE), values.get(SettingKey.LOGO_PATH), values.get(SettingKey.BILL_FOOTER),
				new BigDecimal(values.get(SettingKey.CASHIER_DISCOUNT_LIMIT)),
				new BigDecimal(values.get(SettingKey.DELIVERY_CHARGE)),
				Integer.parseInt(values.get(SettingKey.PAPER_WIDTH)),
				Integer.parseInt(values.get(SettingKey.DAY_START_HOUR)));
	}

	@Override
	@Transactional
	public SettingsResponse update(SettingsRequest request) {
		if (!PAPER_WIDTHS.contains(request.paperWidth())) {
			throw new InvalidInputException("paperWidth", "Use 58 or 80 mm.");
		}
		save(SettingKey.RESTAURANT_NAME, request.restaurantName().trim());
		save(SettingKey.ADDRESS, TextUtil.trimToNull(request.address()));
		save(SettingKey.PHONE, TextUtil.trimToNull(request.phone()));
		save(SettingKey.BILL_FOOTER, TextUtil.trimToNull(request.billFooter()));
		save(SettingKey.CASHIER_DISCOUNT_LIMIT, request.cashierDiscountLimit().toPlainString());
		save(SettingKey.DELIVERY_CHARGE, request.deliveryCharge().toPlainString());
		save(SettingKey.PAPER_WIDTH, request.paperWidth().toString());
		save(SettingKey.DAY_START_HOUR, request.dayStartHour().toString());
		return find();
	}

	@Override
	@Transactional
	public SettingsResponse setLogo(byte[] image) {
		replaceLogo(imageService.save(image));
		return find();
	}

	@Override
	@Transactional
	public SettingsResponse removeLogo() {
		replaceLogo(null);
		return find();
	}

	private void replaceLogo(String newLogo) {
		String oldLogo = find().logoPath();
		save(SettingKey.LOGO_PATH, newLogo);
		imageService.deleteUnusedLater(oldLogo, newLogo);
	}

	/** Every key has a row from the migration. */
	private void save(SettingKey key, String value) {
		settingRepository.findById(key).orElseThrow().setValue(value);
	}

}
