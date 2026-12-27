package edu.sit.tutoring.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.sit.tutoring.data.DataManager;
import edu.sit.tutoring.data.DataPaths;
import edu.sit.tutoring.model.PeerMentor;
import edu.sit.tutoring.model.Student;
import edu.sit.tutoring.model.Subject;
import edu.sit.tutoring.model.TutoringRequest;
import edu.sit.tutoring.model.User;
import edu.sit.tutoring.model.enums.RequestStatus;
import org.junit.jupiter.api.function.Executable;
import java.util.Arrays;
import java.nio.file.DirectoryStream;

/**
 * The request state machine (D11). Six legal transitions and one test per illegal move,
 * because the illegal moves are the feature: a status that can go backwards makes Day 16's
 * assignment impossible to reason about.
 */
class TutoringRequestServiceTest {

    private static final Path ROOT = Path.of("target", "test-data", "TutoringRequestServiceTest");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

    private DataManager manager;
    private TutoringRequestService requests;
    private Student amina;
    private PeerMentor bilal;
    private Student zara;

    @BeforeEach
    void freshStore() throws IOException {
        deleteQuietly(ROOT);
        manager = new DataManager(new DataPaths(ROOT));
        manager.loadAll();

        manager.getData().addSubject(new Subject("CS102", "Databases"));
        manager.getData().addSubject(new Subject("MA201", "Discrete Mathematics"));

        amina = new Student("U-0001", "Amina Yusuf", "amina", "amina@student.sit.edu",
                "salt", "hash", true, TODAY, "BSc Computing", 2, Arrays.asList(), Arrays.asList());
        bilal = new PeerMentor("U-0002", "Bilal Khan", "bilal", "bilal@student.sit.edu",
                "salt", "hash", true, TODAY, Arrays.asList("CS102"), Arrays.asList());
        zara = new Student("U-0003", "Zara Idris", "zara", "zara@student.sit.edu",
                "salt", "hash", true, TODAY, "BSc IT", 1, Arrays.asList(), Arrays.asList());
        manager.getData().addUser(amina);
        manager.getData().addUser(bilal);
        manager.getData().addUser(zara);
        manager.saveUsers();

        requests = new TutoringRequestService(manager, fixedClock());
    }

    @AfterEach
    void cleanUp() throws IOException {
        deleteQuietly(ROOT);
    }

    // ------------------------------------------------------------------ create

    @Test
    void aNewRequestIsPendingStoredAndSurvivesARestart() {
        TutoringRequest request = requests.createRequest(amina, bilal, "cs102", "  Help with joins  ");

        assertEquals(RequestStatus.PENDING, request.getStatus());
        assertEquals("CS102", request.getSubjectCode(), "the catalogue spelling is stored");
        assertEquals("Help with joins", request.getMessage(), "the message is trimmed");
        assertEquals(TODAY, request.getCreatedAt());
        assertEquals("RQ-0001", request.getId());

        DataManager reopened = reopenedStore();
        assertEquals(1, reopened.getData().getRequests().size());
        assertEquals("Help with joins", reopened.getData().getRequests().get(0).getMessage());
    }

    @Test
    void aRequestToYourselfIsRefused() {
        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                requests.createRequest(amina, amina, "CS102", "");
            }
        });
        assertTrue(refused.getMessage().contains("yourself"), refused.getMessage());
    }

    @Test
    void aSecondPendingRequestForTheSamePairAndSubjectIsRefused() {
        requests.createRequest(amina, bilal, "CS102", "");

        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                requests.createRequest(amina, bilal, "cs102", "");
            }
        });

        assertTrue(refused.getMessage().contains("pending"), refused.getMessage());
        assertEquals(1, manager.getData().getRequests().size());
    }

    @Test
    void aSubjectOutsideTheCatalogueIsRefused() {
        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                requests.createRequest(amina, bilal, "CS999", "");
            }
        });
    }

    // ------------------------------------------------------------------ transitions

    @Test
    void theRecipientAcceptsAndTheAnswerDateIsRecorded() {
        TutoringRequest request = requests.createRequest(amina, bilal, "CS102", "");

        requests.accept(request.getId(), bilal);

        assertEquals(RequestStatus.ACCEPTED, request.getStatus());
        assertEquals(TODAY, request.getRespondedAt());
    }

    @Test
    void theRecipientRejects() {
        TutoringRequest request = requests.createRequest(amina, bilal, "CS102", "");

        requests.reject(request.getId(), bilal);

        assertEquals(RequestStatus.REJECTED, request.getStatus());
    }

    @Test
    void acceptingTwiceIsRefused() {
        TutoringRequest request = requests.createRequest(amina, bilal, "CS102", "");
        requests.accept(request.getId(), bilal);

        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                requests.accept(request.getId(), bilal);
            }
        });
        assertTrue(refused.getMessage().contains("accepted"), refused.getMessage());
    }

    @Test
    void rejectingAnAcceptedRequestIsRefused() {
        TutoringRequest request = requests.createRequest(amina, bilal, "CS102", "");
        requests.accept(request.getId(), bilal);

        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                requests.reject(request.getId(), bilal);
            }
        });
        assertEquals(RequestStatus.ACCEPTED, request.getStatus());
    }

    @Test
    void onlyTheRecipientCanAnswer() {
        TutoringRequest request = requests.createRequest(amina, bilal, "CS102", "");

        IllegalArgumentException refused = assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                requests.accept(request.getId(), zara);
            }
        });

        assertTrue(refused.getMessage().contains("sent to"), refused.getMessage());
        assertEquals(RequestStatus.PENDING, request.getStatus());
    }

    @Test
    void theSenderCancelsAndOnlyTheSender() {
        TutoringRequest request = requests.createRequest(amina, bilal, "CS102", "");

        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                requests.cancel(request.getId(), bilal);
            }
        });

        requests.cancel(request.getId(), amina);
        assertEquals(RequestStatus.CANCELLED, request.getStatus());

        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                requests.cancel(request.getId(), amina);
            }
        });
    }

    @Test
    void anIllegalMoveLeavesTheStoredFileUnchanged() throws IOException {
        TutoringRequest request = requests.createRequest(amina, bilal, "CS102", "");
        String before = Files.readString(new DataPaths(ROOT).requestsFile());

        assertThrows(IllegalArgumentException.class, new Executable() {
            @Override
            public void execute() {
                requests.accept(request.getId(), zara);
            }
        });

        assertEquals(before, Files.readString(new DataPaths(ROOT).requestsFile()));
    }

    // ------------------------------------------------------------------ reads

    @Test
    void sentReceivedAndHistoryAreSeparateLists() {
        TutoringRequest first = requests.createRequest(amina, bilal, "CS102", "");
        requests.createRequest(zara, amina, "MA201", "");

        assertEquals(Arrays.asList(first), requests.listSent(amina.getId()));
        assertEquals(1, requests.listReceived(amina.getId()).size(), "zara asked amina");
        assertEquals(1, requests.listReceived(bilal.getId()).size());
        assertEquals(2, requests.requestsFor(amina.getId()).size(),
                "history contains both directions");
        assertTrue(requests.listSent(zara.getId()).get(0).getSubjectCode().equals("MA201"));
    }

    // ------------------------------------------------------------------ helpers

    private static Clock fixedClock() {
        return Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault());
    }

    private DataManager reopenedStore() {
        DataManager reopened = new DataManager(new DataPaths(ROOT));
        reopened.loadAll();
        return reopened;
    }

    private static void deleteQuietly(Path folder) throws IOException {
        deleteTree(folder);
    }


    private static void deleteTree(Path folder) throws IOException {
        if (Files.notExists(folder)) {
            return;
        }
        if (Files.isDirectory(folder)) {
            DirectoryStream<Path> children = Files.newDirectoryStream(folder);
            try {
                for (Path child : children) {
                    deleteTree(child);
                }
            } finally {
                children.close();
            }
        }
        Files.deleteIfExists(folder);
    }
}
