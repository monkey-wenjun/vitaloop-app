package nodomain.freeyourgadget.gadgetbridge.service.devices.huawei.requests;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

import nodomain.freeyourgadget.gadgetbridge.devices.huawei.HuaweiPacket;
import nodomain.freeyourgadget.gadgetbridge.devices.huawei.packets.Contacts;
import nodomain.freeyourgadget.gadgetbridge.model.Contact;
import nodomain.freeyourgadget.gadgetbridge.service.devices.huawei.IHuaweiSupport;

public class SendSetContactsRequest extends Request {
    private static final Logger LOG = LoggerFactory.getLogger(SendSetContactsRequest.class);

    private final ArrayList<? extends Contact> contacts;
    int maxCount;
    /** 手表是否接受本次联系人写入；给上层判断"同步成功"用。 */
    public boolean isOk;

    public SendSetContactsRequest(IHuaweiSupport support,ArrayList<? extends Contact> contacts, int maxCount) {
        super(support);
        this.serviceId = Contacts.id;
        this.commandId = Contacts.ContactsSet.id;
        this.contacts = contacts;
        this.maxCount = maxCount;
    }

    @Override
    protected List<byte[]> createRequest() throws RequestCreationException {
        try {
            return new Contacts.ContactsSet.Request(paramsProvider, this.contacts, this.maxCount).serialize();
        } catch (HuaweiPacket.CryptoException e) {
            throw new RequestCreationException(e);
        }
    }

    @Override
    protected void processResponse() {
        if (receivedPacket instanceof Contacts.ContactsSet.Response) {
            isOk = ((Contacts.ContactsSet.Response) receivedPacket).isOk;
            if (isOk) {
                LOG.debug("Contacts set");
            } else {
                LOG.warn("Error set contacts");
            }
        } else {
            LOG.error("Set Contacts response is not of type ContactsSet response");
        }
    }
}
