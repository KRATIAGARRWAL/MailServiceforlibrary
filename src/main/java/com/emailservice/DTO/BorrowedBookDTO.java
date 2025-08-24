package com.emailservice.DTO;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;


@Data
@Builder
public class BorrowedBookDTO {
    private Long id;
    private UserDTO user;
    private BookDTO book;
    private LocalDate borrowDate;
    private LocalDate dueDate;
    private boolean returned;


}
