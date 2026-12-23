package cn.xuetu.attachment.service;

import cn.xuetu.attachment.dto.AssignmentAttachments;
import cn.xuetu.attachment.dto.AttachmentDownload;
import cn.xuetu.attachment.dto.AttachmentStatistics;
import cn.xuetu.attachment.dto.AttachmentView;
import cn.xuetu.support.dto.TicketView;
import cn.xuetu.teaching.dto.AssignmentView;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface BusinessAttachmentService {
    AssignmentAttachments assignment(long account, long id);

    List<AttachmentView> addMaterials(long account, long id, List<MultipartFile> files);

    void removeMaterial(long account, long id, long attachmentId);

    AssignmentView submit(long account, long id, String content, List<MultipartFile> files);

    List<AttachmentView> submission(long account, long id);

    List<AttachmentView> ticket(long account, long id);

    TicketView createTicket(
            long account,
            String title,
            String category,
            String content,
            Long orderId,
            List<MultipartFile> files);

    TicketView reply(
            long account,
            long id,
            String content,
            String status,
            String priority,
            List<MultipartFile> files);

    AttachmentDownload download(long account, long id);

    AttachmentStatistics statistics(long account);
}
