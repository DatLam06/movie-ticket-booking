package com.example.movieticketbooking.qa;

import com.example.movieticketbooking.dto.SeatBookingDTO;
import com.example.movieticketbooking.entity.*;
import com.example.movieticketbooking.exception.SeatAlreadyBookedException;
import com.example.movieticketbooking.repository.*;
import com.example.movieticketbooking.service.*;
import org.springframework.context.annotation.*;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.*;
import org.springframework.orm.jpa.vendor.HibernateJpaVendorAdapter;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Value;
import jakarta.annotation.PreDestroy;
import jakarta.persistence.EntityManagerFactory;
import javax.sql.DataSource;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

@Component
public class FastConcurrencyRunner {
    public static final String DB = "movie_ticket_booking_test";
    private static final String URL = "jdbc:mysql://localhost:3306/"+DB+"?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Ho_Chi_Minh&allowPublicKeyRetrieval=true&useSSL=false&connectTimeout=5000&socketTimeout=30000";
    @Value("${qa.concurrency.password:${spring.datasource.password:}}") private String password;
    @Value("${qa.concurrency.username:root}") private String username;
    private AnnotationConfigApplicationContext isolated;
    // Deliberately not a @Configuration/@Component: register ONLY in independent QA context.
    @EnableJpaRepositories(basePackageClasses=BookingRepository.class)
    @EnableTransactionManagement
    @Import({BookingService.class, PaymentService.class})
    static class QaJpa {
        @Bean LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource ds) {
            var factory = new LocalContainerEntityManagerFactoryBean();
            factory.setDataSource(ds);
            factory.setPackagesToScan("com.example.movieticketbooking.entity");
            factory.setJpaVendorAdapter(new HibernateJpaVendorAdapter());
            factory.setJpaPropertyMap(Map.of("hibernate.hbm2ddl.auto","validate", "hibernate.physical_naming_strategy","org.hibernate.boot.model.naming.PhysicalNamingStrategyStandardImpl", "hibernate.show_sql","false"));
            return factory;
        }
        @Bean JpaTransactionManager transactionManager(EntityManagerFactory emf) { return new JpaTransactionManager(emf); }
    }
    private synchronized AnnotationConfigApplicationContext context() throws Exception {
        if (isolated != null && isolated.isActive()) return isolated;
        var ds = new DriverManagerDataSource(URL, username, password);
        ds.setDriverClassName("com.mysql.cj.jdbc.Driver");
        try(var c = ds.getConnection()) {
            if (!DB.equalsIgnoreCase(c.getCatalog())) throw new IllegalStateException("Sai database kiểm thử");
        }
        var ctx = new AnnotationConfigApplicationContext();
        try {
            ctx.registerBean(DataSource.class, () -> ds);
            ctx.register(QaJpa.class);
            ctx.refresh();
            isolated=ctx;
            return ctx;
        } catch (Exception e) { ctx.close(); throw e; }
    }
    @PreDestroy public synchronized void close() { if(isolated!=null) isolated.close(); }
    public record Result(int showtime, String seats, int success, int conflicts, int errors, long millis, String message) {}
    public record Run(Result same, Result different, long millis) {}
    private record Fixture(int movie, int cinema, int room, int user, int show1, int show2) {}
    private int insert(JdbcTemplate j, String sql, Object... params) {
        var key = new GeneratedKeyHolder();
        j.update(c -> { var s=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS); for(int i=0;i<params.length;i++)s.setObject(i+1,params[i]); return s; },key);
        return Objects.requireNonNull(key.getKey()).intValue();
    }
    public synchronized Run run(Consumer<String> progress) throws Exception {
        long begin=System.nanoTime();
        progress.accept("Kết nối database test và chuẩn bị dữ liệu…");
        var ctx=context();
        var jdbc=new JdbcTemplate(ctx.getBean(DataSource.class));
        var tx=new TransactionTemplate(ctx.getBean(JpaTransactionManager.class));
        String token=UUID.randomUUID().toString().substring(0,12);
        Fixture f=Objects.requireNonNull(tx.execute(s -> {
            jdbc.update("INSERT INTO Role(role_name) VALUES ('CUSTOMER') ON DUPLICATE KEY UPDATE role_name=role_name");
            int role=Objects.requireNonNull(jdbc.queryForObject("SELECT role_id FROM Role WHERE role_name='CUSTOMER'",Integer.class));
            int user=insert(jdbc,"INSERT INTO Users(role_id,full_name,email,password,status) VALUES (?,?,?,?,?)",role,"QA "+token,"qa-"+token+"@example.invalid","!disabled-qa-account!","ACTIVE");
            int movie=insert(jdbc,"INSERT INTO Movie(title,duration,status) VALUES (?,?,?)","Phim kiểm thử "+token,120,"NOW_SHOWING");
            int cinema=insert(jdbc,"INSERT INTO Cinema(cinema_name,address,status) VALUES (?,?,?)","Rạp QA "+token,"Môi trường kiểm thử","ACTIVE");
            int room=insert(jdbc,"INSERT INTO Room(cinema_id,room_name,total_rows,seats_per_row,capacity,room_type) VALUES (?,?,?,?,?,?)",cinema,"Phòng QA",1,5,5,"2D");
            for(int i=1;i<=5;i++) insert(jdbc,"INSERT INTO Seat(room_id,seat_number,row_label,col_number,seat_type,status) VALUES (?,?,?,?,?,?)",room,"A"+i,"A",i,"NORMAL","ACTIVE");
            LocalDateTime start=LocalDateTime.now().plusDays(1).withNano(0);
            int a=insert(jdbc,"INSERT INTO Showtime(movie_id,room_id,start_time,end_time,ticket_price,status) VALUES (?,?,?,?,?,?)",movie,room,start,start.plusHours(2),80000,"AVAILABLE");
            int b=insert(jdbc,"INSERT INTO Showtime(movie_id,room_id,start_time,end_time,ticket_price,status) VALUES (?,?,?,?,?,?)",movie,room,start.plusHours(3),start.plusHours(5),80000,"AVAILABLE");
            return new Fixture(movie,cinema,room,user,a,b);
        }));
        boolean safeToClean=true;
        try {
            var service=ctx.getBean(BookingService.class);
            var user=ctx.getBean(UsersRepository.class).findById(f.user()).orElseThrow();
            progress.accept("Kịch bản 1/2: 20 luồng cùng đặt A1…");
            var a=measure(service,user,f.show1(),true);
            progress.accept("Kịch bản 2/2: 2 luồng đặt A1 và A5…");
            var b=measure(service,user,f.show2(),false);
            return new Run(a,b,(System.nanoTime()-begin)/1_000_000);
        } catch (UnfinishedWorkers e) { safeToClean=false; throw e; }
        finally {
            if(safeToClean) {
                progress.accept("Dọn dữ liệu kiểm thử…");
                tx.executeWithoutResult(s -> {
                    jdbc.update("DELETE d FROM BookingDetail d JOIN Booking b ON d.booking_id=b.booking_id WHERE b.user_id=? AND b.showtime_id IN (?,?)",f.user(),f.show1(),f.show2());
                    jdbc.update("DELETE FROM Booking WHERE user_id=? AND showtime_id IN (?,?)",f.user(),f.show1(),f.show2());
                    jdbc.update("DELETE FROM Showtime WHERE showtime_id IN (?,?)",f.show1(),f.show2());
                    jdbc.update("DELETE FROM Seat WHERE room_id=?",f.room());
                    jdbc.update("DELETE FROM Room WHERE room_id=?",f.room());
                    jdbc.update("DELETE FROM Cinema WHERE cinema_id=?",f.cinema());
                    jdbc.update("DELETE FROM Movie WHERE movie_id=?",f.movie());
                    jdbc.update("DELETE FROM Users WHERE user_id=?",f.user());
                });
            }
        }
    }
    private static class UnfinishedWorkers extends IllegalStateException { UnfinishedWorkers(){super("Luồng chưa kết thúc; giữ lại dữ liệu QA để tránh dọn khi giao dịch còn chạy.");} }
    private Result measure(BookingService service, Users user,int showtime, boolean same) throws Exception {
        var seats=service.getSeatMap(showtime).stream().filter(s->"AVAILABLE".equals(s.state())).toList();
        if(seats.size()<2) throw new IllegalStateException("Dữ liệu QA không đủ ghế trống");
        int n=same?20:2; long begin=System.nanoTime();
        var pool=Executors.newFixedThreadPool(n); var ready=new CountDownLatch(n); var start=new CountDownLatch(1);
        var tasks=new ArrayList<Future<Integer>>(); var errors=new ConcurrentLinkedQueue<String>();
        int ok=0, conflict=0, other=0;
        try {
            for(int i=0;i<n;i++) {
                SeatBookingDTO seat=seats.get(same ? 0 : (i == 0 ? 0 : seats.size() - 1));                tasks.add(pool.submit(()->{ ready.countDown(); start.await(); try {service.createPendingBooking(showtime,List.of(seat.id()),user);return 1;} catch(SeatAlreadyBookedException e){return 2;} catch(Exception e){errors.add(e.getClass().getSimpleName());return 3;} }));
            }
            if(!ready.await(5,TimeUnit.SECONDS))throw new IllegalStateException("Luồng không sẵn sàng");
            start.countDown(); long deadline=System.nanoTime()+TimeUnit.SECONDS.toNanos(35);
            for(var task:tasks){int v=task.get(Math.max(1,deadline-System.nanoTime()),TimeUnit.NANOSECONDS);if(v==1)ok++;else if(v==2)conflict++;else other++;}
        } finally {
            start.countDown(); pool.shutdownNow();
            if(!pool.awaitTermination(35,TimeUnit.SECONDS)) throw new UnfinishedWorkers();
        }
        return new Result(showtime,same?seats.get(0).number():seats.get(0).number()+" / "+seats.get(1).number(),ok,conflict,other,(System.nanoTime()-begin)/1_000_000,String.join(", ",new LinkedHashSet<>(errors)));
    }
}
