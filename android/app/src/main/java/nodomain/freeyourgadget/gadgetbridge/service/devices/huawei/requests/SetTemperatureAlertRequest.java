/*  Copyright (C) 2026 Vitaloop

    This file is part of Gadgetbridge.

    Gadgetbridge is free software: you can redistribute it and/or modify
    it under the terms of the GNU Affero General Public License as published
    by the Free Software Foundation, either version 3 of the License, or
    (at your option) any later version.

    Gadgetbridge is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU Affero General Public License for more details.

    You should have received a copy of the GNU Affero General Public License
    along with this program.  If not, see <https://www.gnu.org/licenses/>. */
package nodomain.freeyourgadget.gadgetbridge.service.devices.huawei.requests;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

import nodomain.freeyourgadget.gadgetbridge.devices.huawei.HuaweiPacket;
import nodomain.freeyourgadget.gadgetbridge.devices.huawei.packets.FitnessData;
import nodomain.freeyourgadget.gadgetbridge.service.devices.huawei.IHuaweiSupport;

/**
 * 体温偏高提醒（华为运动健康「体温偏高提醒」）：手表侧连续监测体温，
 * 持续 10 分钟高于 37.2℃ 时由手表发出提醒。
 * 协议：service 7 / command 0x2a，TLV 01=02(偏高提醒) 02=开关 03=阈值(372=37.2℃)。
 */
public class SetTemperatureAlertRequest extends Request {
    private static final Logger LOG = LoggerFactory.getLogger(SetTemperatureAlertRequest.class);
    private static final int HIGH_TEMPERATURE_THRESHOLD_TENTHS = 372;

    private final boolean enable;

    public SetTemperatureAlertRequest(IHuaweiSupport support, boolean enable) {
        super(support);
        this.enable = enable;
        this.serviceId = FitnessData.id;
        this.commandId = FitnessData.SkinTemperatureMeasurement.id;
        this.addToResponse = false;
    }

    @Override
    protected List<byte[]> createRequest() throws RequestCreationException {
        if (enable) {
            LOG.info("Attempting to enable elevated temperature alert (37.2C)");
        } else {
            LOG.info("Attempting to disable elevated temperature alert");
        }
        try {
            return new FitnessData.SkinTemperatureMeasurement.Request(
                    paramsProvider,
                    FitnessData.SkinTemperatureMeasurement.TYPE_HIGH_TEMPERATURE_ALERT,
                    enable,
                    enable ? HIGH_TEMPERATURE_THRESHOLD_TENTHS : 0
            ).serialize();
        } catch (HuaweiPacket.CryptoException e) {
            throw new RequestCreationException(e);
        }
    }

    @Override
    protected void processResponse() {
        LOG.debug("handle SetTemperatureAlertRequest");
    }
}
