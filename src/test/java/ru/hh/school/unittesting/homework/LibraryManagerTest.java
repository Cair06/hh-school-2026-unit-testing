package ru.hh.school.unittesting.homework;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LibraryManagerTest {

  @Mock
  private NotificationService notificationService;
  @Mock
  private UserService userService;
  @InjectMocks
  private LibraryManager libraryManager;

  @Test
  void addBookShouldIncreaseAvailableCopies() {
    libraryManager.addBook("book1", 5);
    assertEquals(5, libraryManager.getAvailableCopies("book1"));
  }

  @Test
  void addBookShouldAccumulateQuantityForExistingBook() {
    libraryManager.addBook("book1", 3);
    libraryManager.addBook("book1", 2);
    assertEquals(5, libraryManager.getAvailableCopies("book1"));
  }

  @Test
  void getAvailableCopiesShouldReturnZeroForUnknownBook() {
    assertEquals(0, libraryManager.getAvailableCopies("unknown"));
  }

  @Test
  void borrowBookShouldReturnFalseAndNotifyIfUserNotActive() {
    when(userService.isUserActive("user1")).thenReturn(false);

    boolean result = libraryManager.borrowBook("book1", "user1");

    assertFalse(result);
    verify(notificationService).notifyUser("user1", "Your account is not active.");
  }

  @Test
  void borrowBookShouldReturnFalseIfNoAvailableCopies() {
    when(userService.isUserActive("user1")).thenReturn(true);

    boolean result = libraryManager.borrowBook("missingBook", "user1");

    assertFalse(result);
  }

  @Test
  void borrowBookShouldDecreaseCopiesAndNotifyOnSuccess() {
    libraryManager.addBook("book1", 3);
    when(userService.isUserActive("user1")).thenReturn(true);

    boolean result = libraryManager.borrowBook("book1", "user1");

    assertTrue(result);
    assertEquals(2, libraryManager.getAvailableCopies("book1"));
    verify(notificationService).notifyUser("user1", "You have borrowed the book: book1");
  }

  @Test
  void returnBookShouldReturnFalseIfBookWasNotBorrowed() {
    boolean result = libraryManager.returnBook("book1", "user1");

    assertFalse(result);
  }

  @Test
  void returnBookShouldReturnFalseIfWrongUser() {
    libraryManager.addBook("book1", 1);
    when(userService.isUserActive("user1")).thenReturn(true);
    libraryManager.borrowBook("book1", "user1");

    boolean result = libraryManager.returnBook("book1", "user2");

    assertFalse(result);
  }

  @Test
  void returnBookShouldIncreaseCopiesAndNotifyOnSuccess() {
    libraryManager.addBook("book1", 1);
    when(userService.isUserActive("user1")).thenReturn(true);
    libraryManager.borrowBook("book1", "user1");

    boolean result = libraryManager.returnBook("book1", "user1");

    assertTrue(result);
    assertEquals(1, libraryManager.getAvailableCopies("book1"));
    verify(notificationService).notifyUser("user1", "You have returned the book: book1");
  }

  @Test
  void calculateDynamicLateFeeShouldThrowExceptionForNegativeDays() {
    var exception = assertThrows(
        IllegalArgumentException.class,
        () -> libraryManager.calculateDynamicLateFee(-1, false, false)
    );
    assertEquals("Overdue days cannot be negative.", exception.getMessage());
  }

  @ParameterizedTest(name = "calculateDynamicLateFee({0} days, bestseller={1}, premium={2}) => {3}")
  @CsvSource({
      "0,  false, false, 0.00",
      "1,  false, false, 0.50",
      "10, false, false, 5.00",
      "10, true,  false, 7.50",
      "10, false, true,  4.00",
      "10, true,  true,  6.00"
  })
  void calculateDynamicLateFeeParameterized(
      int overdueDays,
      boolean isBestseller,
      boolean isPremiumMember,
      double expectedFee
  ) {
    assertEquals(expectedFee, libraryManager.calculateDynamicLateFee(overdueDays, isBestseller, isPremiumMember), 0.001);
  }
}
