package project.yugo.auth.dto.response;
import lombok.Builder;
import lombok.Data;
import java.util.UUID;

@Data
@Builder
public class DocumentVerificationResponse {
    private UUID documentId;
    private String status;
    private String message;
}
