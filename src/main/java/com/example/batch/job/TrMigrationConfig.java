package com.example.batch.job;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.JobBuilderFactory;
import org.springframework.batch.core.configuration.annotation.JobScope;
import org.springframework.batch.core.configuration.annotation.StepBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.batch.item.ItemReader;
import org.springframework.batch.item.ItemWriter;
import org.springframework.batch.item.data.RepositoryItemReader;
import org.springframework.batch.item.data.RepositoryItemWriter;
import org.springframework.batch.item.data.builder.RepositoryItemReaderBuilder;
import org.springframework.batch.item.data.builder.RepositoryItemWriterBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Sort;

import javax.transaction.TransactionScoped;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class TrMigrationConfig {
    private final JobBuilderFactory jobBuilderFactory;
    private final StepBuilderFactory stepBuilderFactory;
    private final OrdersRepository ordersRepository;
    private final AccountsRepository accountsRepository;

    @Bean
    public Job trMigrationJob(Step trMigrationStep) {
        return jobBuilderFactory.get("trMigrationJob")
                .incrementer(new RunIdIncrementer())
                .start(trMigrationStep)
                .build();
    }

    @Bean
    @JobScope
    public Step trMigrationStep(ItemReader<Orders> trOrdersReader, ItemProcessor<Orders, Accounts> ordersAccountsItemProcessor, ItemWriter<Accounts> trAccountWriter) {
        return stepBuilderFactory.get("trMigrationStep")
                .<Orders, Accounts>chunk(5) // 5개의 데이터 단위로 처리를 하겠다. 읽어온 데이터틑 Order 타입이고, 쓸 타입도 Order 타입이다. 이전에는 트랜잭션을 반복문을 걸고 5개단위로 트랜잭션을 끊어주도록 되어있는데 배치 사용하면 자동으로 됨.
                .reader(trOrdersReader)
//                .writer(new ItemWriter<Orders>() {
//                    @Override
//                    public void write(List<? extends Orders> items) throws Exception {
//                        items.forEach(item -> {
//                            log.info("Item: {}", item);
//                        });
//                    }
//                })
                .processor(ordersAccountsItemProcessor)
                .writer(trAccountWriter)
                .build();

    }

    @Bean
    @StepScope
    public ItemProcessor<Orders, Accounts> orderToAccountProcessor() {
        return new ItemProcessor<Orders, Accounts>() {
            @Override
            public Accounts process(Orders orders) throws Exception {
                return new Accounts(orders);
            }
        };
    }

    @Bean
    @StepScope
    public RepositoryItemWriter<Accounts> trAccountWriter() {
        return new RepositoryItemWriterBuilder<Accounts>()
                .repository(accountsRepository)
                .methodName("save")
                .build();
    }

    @Bean
    @StepScope
    public RepositoryItemReader<Orders> trOrdersReader() {
        return new RepositoryItemReaderBuilder<Orders>()
                .name("trOrdersReader")
                .repository(ordersRepository)
                .methodName("findAll")
                .pageSize(5)
                .arguments(Arrays.asList())
                .sorts(Collections.singletonMap("id", Sort.Direction.ASC))
                .build();
    }
}
