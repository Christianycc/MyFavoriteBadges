package fr.cnam.foad.nfa035.badges.engine;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.configuration.annotation.EnableBatchProcessing;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Entry and orchestration class for the {@code badges-engine} batch module, responsible
 * for launching and scheduling the {@code badgesDefragJob} Spring Batch job.
 *
 * <p>Combines:
 * <ul>
 *   <li>{@link SpringBootApplication} (excluding {@code DataSourceAutoConfiguration} since batch
 *       infrastructure/storage is configured separately without a relational datasource),</li>
 *   <li>{@link EnableBatchProcessing} to enable Spring Batch infrastructure beans ({@link JobLauncher}, {@link Job}),</li>
 *   <li>{@link EnableScheduling} to trigger periodic execution via {@link Scheduled}, and</li>
 *   <li>{@link CommandLineRunner} to execute the job once right after startup.</li>
 * </ul>
 */
@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})
@EnableScheduling
@EnableBatchProcessing
public class BadgesDefragmentationBatch implements CommandLineRunner {

    /**
     * Spring Batch launcher used to start {@link #badgesDefragJob} with a given set of {@link JobParameters}.
     */
    @Autowired
    JobLauncher jobLauncher;

    /**
     * Configured Spring Batch defragmentation job defined in {@link BadgesDefragmentationConfiguration}.
     */
    @Autowired
    Job badgesDefragJob;

    /**
     * Runs once immediately after the Spring application context finishes starting up.
     * Launches {@code badgesDefragJob} with an empty parameter set (without a unique job ID).
     *
     * @param args command-line arguments passed to the application
     * @throws Exception if launching or executing the batch job fails
     */
    @Override
    public void run(String... args) throws Exception {
        JobParametersBuilder paramsBuilder = new JobParametersBuilder();
        jobLauncher.run(badgesDefragJob, paramsBuilder.toJobParameters());
    }

    /**
     * Scheduled task running every 10 seconds ({@code *}{@code /10 * * * * ?}).
     * Attaches a unique {@code JobID} parameter based on the current timestamp so Spring Batch
     * treats each scheduled trigger as a new job instance rather than a duplicate execution.
     *
     * @throws Exception if building parameters or launching the batch job fails
     */
    @Scheduled(cron = "*/10 * * * * ?")
    public void perform() throws Exception {
        JobParameters params = new JobParametersBuilder()
                .addString("JobID", String.valueOf(System.currentTimeMillis()))
                .toJobParameters();
        jobLauncher.run(badgesDefragJob, params);
    }

    /**
     * Application entry point.
     * Starts the Spring context using {@link BadgesDefragmentationConfiguration} as the primary source.
     * Note: because {@code BadgesDefragmentationConfiguration.class} is passed here instead of
     * {@code BadgesDefragmentationBatch.class}, running this {@code main} method directly uses that
     * configuration class as the application root.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        SpringApplication.run(BadgesDefragmentationConfiguration.class, args);
    }

}