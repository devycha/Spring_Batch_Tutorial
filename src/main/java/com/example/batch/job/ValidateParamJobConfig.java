package com.example.batch.job;

import lombok.RequiredArgsConstructor;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.configuration.annotation.JobBuilderFactory;
import org.springframework.batch.core.configuration.annotation.JobScope;
import org.springframework.batch.core.configuration.annotation.StepBuilderFactory;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.CompositeJobParametersValidator;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;

/**
 * run: --spring.batch.job.names=validateParamJob -fileName=test.csv
 */
@Configuration
@RequiredArgsConstructor
public class ValidateParamJobConfig {
    private final JobBuilderFactory jobBuilderFactory;
    private final StepBuilderFactory stepBuilderFactory;

    @Bean
    public Job validateParamJob(Step validateParamStep) {
        return jobBuilderFactory.get("validateParamJob")
                .incrementer(new RunIdIncrementer())
                // .validator(new FileParamValidator()) // 여러개의 validator도 적용 가능 CompositeJobParametersValidator
                .validator(multipleValidator()) // 여러개의 validator도 적용 가능 CompositeJobParametersValidator
                .start(validateParamStep)
                .build();
    }

    @Bean
    @JobScope
    public Step validateParamStep(Tasklet validateParamTask) {
        // 단순한 작업만 한다그러면 itemReader -> Processor -> itemWriter 구조 필요 없이 바로 tasklet 으로 진행
        // spring boot 3 에서는 tasklet -> deprecated
        return stepBuilderFactory.get("validateParamStep")
                .tasklet(validateParamTask)
                .build();
    }

    @Bean
    @StepScope
    public Tasklet validateParamTask(@Value("#{jobParameters['fileName']}") String fileName) {
        return new Tasklet() {
            @Override
            public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
                System.out.println("Validate Param: " + fileName);

                return RepeatStatus.FINISHED;
            }
        };
    }

    private CompositeJobParametersValidator multipleValidator() {
        CompositeJobParametersValidator validator = new CompositeJobParametersValidator();
        validator.setValidators(Arrays.asList(new FileParamValidator()));

        return validator;
    }
}
