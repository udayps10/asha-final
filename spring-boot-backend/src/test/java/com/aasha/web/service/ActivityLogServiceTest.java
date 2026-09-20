package com.aasha.web.service;
import com.aasha.web.repository.ActivityLogRepository;
import org.junit.jupiter.api.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.List;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class ActivityLogServiceTest {
 ActivityLogRepository repository=mock(ActivityLogRepository.class);
 ActivityLogService service=new ActivityLogService();
 @BeforeEach void setup(){ReflectionTestUtils.setField(service,"repository",repository);}
 @AfterEach void clear(){SecurityContextHolder.clearContext();}
 @Test void recordsVerifiedActorAndAction() {
  SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("officer-id",null,List.of(new SimpleGrantedAuthority("ROLE_OFFICIAL"))));
  service.record("DISABLE_OFFICER","OFFICER","target-id");
  verify(repository).save(argThat(log->"officer-id".equals(log.getActor()) && "target-id".equals(log.getEntityId())
    && "DISABLE_OFFICER".equals(log.getAction()) && log.getCreatedAt()!=null));
 }
 @Test void paginationCannotRequestUnboundedHistory(){
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.list(0,101));
  assertThrows(org.springframework.web.server.ResponseStatusException.class,()->service.list(-1,10));
  verifyNoInteractions(repository);
 }
}
